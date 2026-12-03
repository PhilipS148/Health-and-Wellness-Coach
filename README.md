# Health and Wellness Coach

Health and Wellness Coach is an Android application developed for the CPSC 491 capstone project at California State University, Fullerton. It helps users track their daily wellness habits, set personal goals, review their progress, and receive personalized wellness guidance from an AI Coach.

## Features

- **Account management:** Register, sign in, sign out, reset passwords, and delete an account.
- **Profile and goals:** Edit personal information, enter optional height and weight in Imperial or Metric units, set daily goals, and choose which wellness categories to track.
- **Dashboard:** View daily goal progress, recent activity, daily check-in averages, and weekly trends.
- **Meals and hydration:** Log meals, calories, and water intake; review and manage previous entries.
- **Workouts:** Record strength exercises, sets, repetitions, weight, walking, and running activities.
- **Steps:** Automatically track daily steps using a compatible Android device and view saved daily totals.
- **Sleep and daily check-ins:** Record sleep duration and rate stress, mood, and energy.
- **Progress:** Review daily, weekly, and monthly reports with charts, goal progress, and activity statistics.
- **AI Coach:** Ask wellness-related questions, analyze recent and historical wellness records for up to 31 days at a time, and receive personalized recommendations based on recorded habits and goals.
- **Reminders:** Configure daily hydration, workout, and check-in notifications.

## Technologies and Architecture

| Component | Technology / Responsibility |
| --- | --- |
| Android front end | Kotlin, Jetpack Compose, Material 3, and Compose Navigation |
| Application logic | ViewModels, repositories, Kotlin coroutines, and input validation |
| Authentication | Firebase Authentication |
| Database | Cloud Firestore for user profiles, goals, preferences, and wellness records |
| AI backend | TypeScript, Cloudflare Workers, and Cloudflare Workers AI |
| Device integration | Android step tracking and local notifications |
| Testing | Gradle and JUnit unit tests, Android instrumentation tests, and manual testing |

The Android application separates its interface, application logic, and data access using a ViewModel and repository architecture. Compose screens display state from ViewModels, which use repositories to access Firebase and Android services. The shared `AppContainer` provides dependencies throughout the application.

The AI Coach communicates with a separate Cloudflare Worker using an authenticated HTTPS request. The Worker verifies the Firebase ID token, retrieves the signed-in user's relevant wellness records, builds a context of up to 31 days (seven days by default), and returns an AI-generated response.

### Project Structure

```text
Health-and-Wellness-Coach/
├── app/
│   └── src/
│       ├── main/       # Android application source and resources
│       ├── test/       # Unit tests
│       └── androidTest/ # Android instrumentation tests
├── backend/
│   └── ai-coach/       # Cloudflare Worker and AI integration
└── README.md
```

The main Kotlin source package contains `ui/` (screens, ViewModels, shared components, and navigation), `data/` (models, repositories, and data sources), `reminders/` (notification support), and `util/` (validation and helper functions).

## Getting Started

### Requirements

- Android Studio with the Android SDK and compatible JDK required by the project's Gradle configuration.
- Git and an internet connection.
- An Android emulator or physical Android device. Automatic step tracking requires a compatible physical device.
- Access to the project's Firebase configuration.

### Build and Run the Android App

1. Clone the repository:

   ```bash
   git clone https://github.com/PhilipS148/Health-and-Wellness-Coach.git
   cd Health-and-Wellness-Coach
   ```

2. Open the repository folder in Android Studio.
3. Ensure the project's Firebase configuration file, `google-services.json`, is available in the `app/` directory. Obtain it from the project maintainers if needed.
4. Sync the Gradle project and allow Android Studio to install the required SDK components.
5. Select the `app` run configuration and an emulator or connected Android device.
6. Click **Run** to install and launch the application.
7. Register an account or sign in with an existing account. Grant physical activity and notification permissions when using the corresponding features.

The Android app uses the deployed AI backend, so running a local backend is not necessary for normal application use.

### Firebase Configuration

For developers setting up their own Firebase environment, register the Android application with package name `io.github.philips148.wellnesscoach`, enable email/password authentication, configure Cloud Firestore and its per-user security rules, and download the corresponding `google-services.json`. The AI backend must also be configured to use the same Firebase project. Obtain the team's existing security rules and configuration before using a separate environment.

The project's Firebase password policy requires at least eight characters, including an uppercase letter, lowercase letter, number, and special character. Configure these requirements with enforcement enabled in Firebase Authentication to keep registration and password recovery consistent. Do not force existing users to upgrade their passwords on sign-in.

### AI Coach Backend

The AI Coach backend is hosted on Cloudflare Workers and uses Cloudflare Workers AI to generate personalized wellness responses.

The backend is already deployed. No local server, Node.js installation, Cloudflare account, or deployment command is required to run the Android application with the existing project configuration.

For developers maintaining the backend, the source code is located in `backend/ai-coach/`. Backend changes can be published using `npm run deploy` after installing dependencies with `npm install` and authenticating with Cloudflare using `npx wrangler login`.

Do not commit passwords, authentication tokens, private credentials, or local secret configuration files.

## Testing

Run these commands from the repository root:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

To compile Android instrumentation tests and run them on a connected emulator or device:

```bash
./gradlew :app:assembleDebugAndroidTest
./gradlew :app:connectedDebugAndroidTest
```

On Windows, use `gradlew.bat` in place of `./gradlew`.

Debug builds and unit tests have passed for the UI/UX redesign. Final end-to-end testing, physical-device step tracking, and release APK verification are separate checks and have not yet been signed off.

## Privacy and Limitations

Firebase Authentication identifies users, and Firestore access is intended to be restricted to each user's own records by security rules. The AI backend verifies the user's Firebase token before retrieving account-specific data. Relevant wellness information is sent to Workers AI to generate responses; authentication credentials are not included in the model context.

The AI Coach provides general wellness guidance, not medical diagnosis or treatment. Responses may be inaccurate. An internet connection is needed for cloud services. Historical analysis is limited to 31 calendar days per request. AI questions are processed independently, and conversation history is not permanently stored. Height and weight are stored as current profile measurements rather than a dated measurement history.

## Team Members and Contributions

| Team Member | Contributions |
| --- | --- |
| Ricardo Pena | Firebase integration, shared architecture and data contracts, profile persistence, summary calculations, AI Coach implementation, UI/UX updates, integration, and testing |
| Philip Sanchez | Initial Android project and data models, account deletion, dashboard and Logs navigation, and project integration |
| Steve Truong | Login, session management, logout, and password reset, project integration and testing |
| Van Tran | Registration, account creation, and password validation, project integration and testing |

## Future Enhancements

- Record weight history, display weight trends in Progress, and allow AI Coach to reference weight changes over time.
- Add conversational context to AI Coach so it can respond to follow-up questions using earlier messages.