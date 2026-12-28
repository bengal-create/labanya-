# LABANYA Android Starter (v0.2.0)

This is the first functional foundation, not the complete vision yet.

## Included
- Android chat UI with English controls and Bengali-first greeting
- Cute pink/purple visual direction
- Configurable HTTPS backend URL
- Starter FastAPI backend that calls Gemini
- On-device SQLite chat history that survives app restarts
- Clear conversation control
- API key kept on the backend, not in the APK

## Build the Android app
1. Install Android Studio on a Windows/Mac/Linux computer.
2. Open this folder in Android Studio.
3. Let Gradle sync.
4. Build > Build Bundle(s) / APK(s) > Build APK(s).
5. The debug APK will be in `app/build/outputs/apk/debug/`.

The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21 and compile SDK 35.
Android Studio may prompt you to install the matching SDK.

## Run the private backend
Use a server you control with HTTPS. Do not expose a development server directly to the public internet.

1. `cd backend`
2. `pip install fastapi uvicorn google-genai`
3. Set `GEMINI_API_KEY` in the server environment.
4. Optionally set `GEMINI_MODEL` to a model available to your Google AI account.
5. Run: `uvicorn main:app --host 0.0.0.0 --port 8000`

Put the deployed HTTPS `/chat` URL in LABANYA Settings.

## Important limitations in this first starter
This is not yet the complete assistant described in the design conversation. It includes local chat-history persistence, but not semantic or multi-layer memory, web/social research, floating overlay, 3D avatar, screen recognition, autonomous background tasks, or self-updating code. Those need separate modules, explicit Android permissions, and careful testing.

For production, add authentication and rate limiting to the backend, use a current Gemini model available to your account, and keep API credentials server-side.

## Build an APK using GitHub Actions (can be started from a phone)

1. Create a GitHub account if you do not already have one.
2. Create a new repository and upload the contents of this project (including the hidden `.github` folder).
3. Open the repository's **Actions** tab and enable Actions if GitHub asks.
4. The `Build LABANYA APK` workflow runs after a push to `main`. You can also select it and tap **Run workflow**.
5. When the run finishes successfully, open that run, find **Artifacts**, and download `LABANYA-debug-apk`.
6. Extract the downloaded artifact ZIP on Android. The APK inside is `app-debug.apk`.

This produces a debug/test APK, not a Play Store release. The AI chat still needs a deployed HTTPS backend URL and a Gemini API key configured on that backend before live AI replies will work.
