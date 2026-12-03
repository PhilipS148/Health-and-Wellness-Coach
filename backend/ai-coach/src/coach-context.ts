import { dateToMillis, FirestoreReadError } from "./firestore";
import type { EntryCollection, FirestoreReader, SavedEntry } from "./firestore";

// These identifiers match TrackingCategories in the Android app.
export const ALL_CATEGORIES = [
    "meals", "hydration", "workouts", "sleep",
    "stress", "mood", "energy", "steps",
];

const DAY_MS = 86400000;
export const MAX_CONTEXT_DAYS = 31;

export interface CoachContextOptions {
    startDate?: string;
    categories?: string[];
    detailCategories?: string[];
    includeProfileMeasurements?: boolean;
}

interface MetricSpec {
    collection: EntryCollection;
    field: string;
    unit: string;
    mode: "sum" | "single" | "average";
    goalKey?: string;
    defaultGoal?: number;
}

interface MeasurementDay {
    date: string;
    entries: number;
    value: number | null;
}

// Use the same daily aggregation as the Progress screen.
const METRICS: Record<string, MetricSpec> = {
    meals: {
        collection: "meals", field: "calories", unit: "kcal",
        mode: "sum", goalKey: "dailyCalorieGoal", defaultGoal: 2000,
    },
    hydration: {
        collection: "water", field: "amountOz", unit: "US fl oz",
        mode: "sum", goalKey: "dailyWaterGoalOz", defaultGoal: 64,
    },
    sleep: {
        collection: "sleep", field: "hoursSlept", unit: "hours",
        mode: "sum", goalKey: "sleepGoalHours", defaultGoal: 8,
    },
    steps: {
        collection: "steps", field: "steps", unit: "steps",
        mode: "single", goalKey: "dailyStepGoal", defaultGoal: 5000,
    },
    stress: {
        collection: "checkIns", field: "stressLevel", unit: "rating (1-10)",
        mode: "average",
    },
    mood: {
        collection: "checkIns", field: "mood", unit: "rating (1-10)",
        mode: "average",
    },
    energy: {
        collection: "checkIns", field: "energyLevel", unit: "rating (1-10)",
        mode: "average",
    },
};

function readNumber(value: unknown, minimum = 0, maximum = Infinity): number {
    if (typeof value !== "number" || !Number.isFinite(value) ||
        value < minimum || value > maximum) {
        throw new FirestoreReadError("A saved wellness record contains an invalid number.", 502);
    }
    return value;
}

function optionalNumber(value: unknown): number | null {
    return value === undefined || value === null ? null : readNumber(value);
}

function readStrings(value: unknown, fallback: string[]): string[] {
    if (value === undefined) return [...fallback];
    if (!Array.isArray(value) || !value.every((item): item is string => typeof item === "string")) {
        throw new FirestoreReadError("Saved profile settings could not be read.", 502);
    }
    return value;
}

// Keep user-entered text bounded. Never interpret saved text as instructions.
function shortText(value: unknown, limit = 120): string | null {
    if (typeof value !== "string" || !value.trim()) return null;
    return value.length > limit ? value.slice(0, limit) + "…" : value;
}

function sum(values: number[]): number {
    return values.reduce((total, value) => total + value, 0);
}

function average(values: number[]): number | null {
    return values.length ? sum(values) / values.length : null;
}

function groupByDate(entries: SavedEntry[]): Map<string, SavedEntry[]> {
    const grouped = new Map<string, SavedEntry[]>();
    for (const entry of entries) {
        const date = entry.fields.date as string;
        const rows = grouped.get(date) ?? [];
        rows.push(entry);
        grouped.set(date, rows);
    }
    return grouped;
}

// Missing records remain null, while a saved zero remains a measurement.
function measurementDays(dates: string[], entries: SavedEntry[], spec: MetricSpec): MeasurementDay[] {
    const grouped = groupByDate(entries);
    return dates.map(date => {
        const rows = grouped.get(date) ?? [];
        if (spec.mode === "single" && (rows.length > 1 || rows.some(entry => entry.id !== date))) {
            throw new FirestoreReadError("Saved step totals need to be checked for this date.", 409);
        }
        const values = rows.map(entry => {
            const raw = entry.fields[spec.field];
            if (spec.mode === "average") {
                if (raw === null || raw === undefined) return null;
                const rating = readNumber(raw, 1, 10);
                if (!Number.isInteger(rating)) {
                    throw new FirestoreReadError("A saved check-in contains an invalid rating.", 502);
                }
                return rating;
            }
            return readNumber(raw);
        }).filter((value): value is number => value !== null);
        return {
            date,
            entries: rows.length,
            value: !values.length ? null : spec.mode === "average" ? average(values) : sum(values),
        };
    });
}

interface StrengthSet {
    repetitions: number;
    weightLbs: number | null;
}

interface WorkoutDetail {
    date: string;
    workoutType: string;
    exerciseName: string | null;
    sets: StrengthSet[];
    distanceMiles: number | null;
    durationMinutes: number | null;
}

function workoutDetail(entry: SavedEntry): WorkoutDetail {
    const fields = entry.fields;
    const workoutType = (shortText(fields.workoutType) ?? "unknown").toLowerCase();
    const rawSets = fields.sets ?? [];
    if (!Array.isArray(rawSets)) {
        throw new FirestoreReadError("A saved workout has invalid sets.", 502);
    }
    const sets = rawSets.map((raw: unknown) => {
        if (!raw || typeof raw !== "object" || Array.isArray(raw)) {
            throw new FirestoreReadError("A saved workout has an invalid set.", 502);
        }
        const set = raw as Record<string, unknown>;
        return {
            repetitions: readNumber(set.repetitions),
            weightLbs: optionalNumber(set.weightLbs),
        };
    });
    return {
        date: fields.date as string,
        workoutType,
        exerciseName: shortText(fields.exerciseName),
        sets,
        distanceMiles: optionalNumber(fields.distanceMiles),
        durationMinutes: optionalNumber(fields.durationMinutes),
    };
}

// Calculate pace only from activities with both valid distance and duration.
function cardioSummary(workouts: WorkoutDetail[], type: "walk" | "run") {
    const rows = workouts.filter(row => row.workoutType === type);
    const durations = rows.flatMap(row => row.durationMinutes === null ? [] : [row.durationMinutes]);
    const distances = rows.flatMap(row => row.distanceMiles === null ? [] : [row.distanceMiles]);
    let paceMinutes = 0;
    let paceMiles = 0;
    for (const row of rows) {
        if (row.durationMinutes !== null && row.durationMinutes > 0 &&
            row.distanceMiles !== null && row.distanceMiles > 0) {
            paceMinutes += row.durationMinutes;
            paceMiles += row.distanceMiles;
        }
    }
    return {
        count: rows.length,
        durationMinutes: durations.length ? sum(durations) : null,
        distanceMiles: distances.length ? sum(distances) : null,
        averagePaceMinutesPerMile: paceMiles > 0 ? paceMinutes / paceMiles : null,
    };
}

export async function buildCoachContext(
    reader: Pick<FirestoreReader, "getProfile" | "getEntries">,
    userId: string,
    endDate: string,
    options: CoachContextOptions = {},
) {
    // Default to seven days, but allow any requested historical period up to 31 days.
    const end = dateToMillis(endDate);
    const startDate = options.startDate ?? new Date(end - 6 * DAY_MS).toISOString().slice(0, 10);
    const start = dateToMillis(startDate);
    const dayCount = (end - start) / DAY_MS + 1;
    if (dayCount < 1 || dayCount > MAX_CONTEXT_DAYS) {
        throw new FirestoreReadError("Choose a date range of up to 31 days.", 400);
    }
    const dates = Array.from({ length: dayCount }, (_, index) =>
        new Date(start + index * DAY_MS).toISOString().slice(0, 10));
    const dateSet = new Set(dates);

    const profile = await reader.getProfile();
    if (!profile) {
        throw new FirestoreReadError("Complete your profile before using the AI coach.", 409);
    }
    if (profile.uid !== userId) {
        throw new FirestoreReadError("The saved profile does not match the signed-in account.", 403);
    }

    // A request may narrow the data, but cannot override the user's tracking preferences.
    const selectedCategories = [...new Set(readStrings(profile.selectedCategories, ALL_CATEGORIES)
        .filter(category => ALL_CATEGORIES.includes(category)))];
    const includedCategories = selectedCategories.filter(category =>
        options.categories === undefined || options.categories.includes(category));
    const detailCategories = options.detailCategories ?? [];
    const wellnessGoals = readStrings(profile.wellnessGoals, []);
    const collections = new Set<EntryCollection>();
    for (const category of includedCategories) {
        if (category === "workouts") collections.add("workouts");
        else if (METRICS[category]) collections.add(METRICS[category].collection);
    }

    // Read each required collection once, even when several ratings share checkIns.
    const records = new Map<EntryCollection, SavedEntry[]>();
    await Promise.all([...collections].map(async collection => {
        const entries = await reader.getEntries(collection, startDate, endDate);
        for (const entry of entries) {
            const date = entry.fields.date;
            if (typeof date !== "string" || !dateSet.has(date)) {
                throw new FirestoreReadError("A saved wellness record contains an invalid date.", 502);
            }
        }
        records.set(collection, entries);
    }));

    const categories: Record<string, unknown> = {};
    let hasRecordedData = false;
    for (const category of includedCategories) {
        if (category === "workouts") {
            const entries = records.get("workouts") ?? [];
            const details = entries.map(workoutDetail);
            const grouped = groupByDate(entries);
            const days = dates.map(date => {
                const rows = grouped.get(date) ?? [];
                const durations = rows.map(row => optionalNumber(row.fields.durationMinutes))
                    .filter((value): value is number => value !== null);
                return {
                    date,
                    entries: rows.length,
                    entriesWithDuration: durations.length,
                    recordedMinutes: durations.length ? sum(durations) : null,
                };
            });
            const strength = details.filter(row => row.workoutType === "strength");
            categories.workouts = {
                days,
                totalEntries: entries.length,
                activeWorkoutDays: days.filter(day => day.entries > 0).length,
                totalRecordedMinutes: sum(days.map(day => day.recordedMinutes ?? 0)),
                entriesWithDuration: sum(days.map(day => day.entriesWithDuration)),
                strengthExerciseCount: strength.length,
                strengthSetCount: sum(strength.map(row => row.sets.length)),
                walking: cardioSummary(details, "walk"),
                running: cardioSummary(details, "run"),
                ...(detailCategories.includes("workouts") ? { records: details } : {}),
            };
            hasRecordedData ||= entries.length > 0;
            continue;
        }

        const spec = METRICS[category];
        if (!spec) continue;
        const entries = records.get(spec.collection) ?? [];
        const days = measurementDays(dates, entries, spec);
        const values = days.map(day => day.value).filter((value): value is number => value !== null);
        const savedGoal = spec.goalKey ? profile[spec.goalKey] : undefined;
        const rawGoal = savedGoal === undefined ? spec.defaultGoal : savedGoal;
        const goal = optionalNumber(rawGoal);
        const dailyGoal = goal !== null && goal > 0 ? goal : null;

        categories[category] = {
            unit: spec.unit,
            dailyGoal,
            goalSource: spec.goalKey ? savedGoal === undefined ? "app_default" : "saved" : null,
            days,
            daysWithMeasurements: values.length,
            average: average(values),
            averageBasis: "days with saved measurements",
            daysWithGoal: dailyGoal === null ? 0 : values.length,
            daysMeetingGoal: dailyGoal === null ? null : values.filter(value =>
                category === "meals" ? value <= dailyGoal : value >= dailyGoal).length,
            ...(category === "meals" && detailCategories.includes("meals") ? {
                records: entries.map(entry => ({
                    date: entry.fields.date,
                    mealName: shortText(entry.fields.mealName),
                    mealType: shortText(entry.fields.mealType),
                    mealTime: shortText(entry.fields.mealTime, 10),
                    calories: readNumber(entry.fields.calories),
                })),
            } : {}),
        };
        hasRecordedData ||= values.length > 0;
    }

    const context = {
        startDate,
        endDate,
        dayCount,
        selectedCategories,
        includedCategories,
        wellnessGoals: wellnessGoals.slice(0, 5).map(goal => goal.slice(0, 200)),
        wellnessGoalsShortened: wellnessGoals.length > 5 || wellnessGoals.slice(0, 5).some(goal => goal.length > 200),
        ...(options.includeProfileMeasurements ? {
            profileMeasurements: {
                heightCm: optionalNumber(profile.heightCm),
                weightKg: optionalNumber(profile.weightKg),
            },
        } : {}),
        hasRecordedData,
        categories,
        notes: [
            "Values describe saved records, not everything the person actually did.",
            "A null daily value means no measurement was saved for that date.",
            "Averages use days with recorded measurements; check-in values are daily averages.",
            "Goal comparisons use current goals, not historical goal settings. Calories count as within goal when at or below the target.",
            "Workout entries are individual exercise records, not necessarily separate sessions.",
            "Workout minutes and pace use recorded durations and distances only.",
            "Meal records contain logged calories, not verified nutrient or macronutrient estimates.",
            "Long user-entered names may be shortened; categories outside includedCategories were not retrieved.",
        ],
    };

    // Prevent unusually large detail requests from silently truncating records.
    if (JSON.stringify(context).length > 48000) {
        throw new FirestoreReadError("Too much wellness data for one response. Try a shorter range or fewer categories.", 422);
    }
    return context;
}
