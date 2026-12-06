# Firebase setup

The app uses Firebase for **Crashlytics** (crash reports) and **Cloud Messaging** (notice pushes, phase 2). Phase 3 adds Auth and Firestore for native surveys. The app builds and runs without any of it: notices still work, they just don't send alerts.

## How the build handles a missing config

`app/build.gradle.kts` checks for `app/google-services.json`:

- **Missing** (the default): the Google Services and Crashlytics Gradle plugins are not applied, `BuildConfig.FIREBASE_CONFIGURED` is `false`, and Firebase never initialises. Crashlytics does nothing, the app subscribes to no push topics, and **Notice alerts** says alerts aren't set up in this build.
- **Present**: both plugins are applied, Crashlytics starts reporting, and the app subscribes to its push topics on launch.

`app/google-services.json` is in `.gitignore`. It is not a secret in the strict sense, but keeping it out of Git lets each environment use its own Firebase project.

## Create the project

1. Create a Firebase project in the [Firebase console](https://console.firebase.google.com/). Per the plan, create it under a shared organisation account with at least two owners.
2. Add an **Android app** with package name `app.upnghub`. Add a second app with `app.upnghub.debug` if you want crash reports from debug builds.
3. Download `google-services.json` and put it at `app/google-services.json`.
4. In the console, open **Crashlytics** and enable it.
5. Cloud Messaging needs no switch in the console for Android. It is free.
6. Build and run. Force a test crash once to confirm reports arrive, and send a test push as described in [notices-and-push.md](notices-and-push.md#testing-on-a-phone).

## Sending pushes from the publish workflow

`scripts/push_notices.py` uses the FCM HTTP v1 API with a service account:

1. Google Cloud console for the same project › **IAM & Admin › Service accounts** › create `notice-publisher`.
2. Give it the role **Firebase Cloud Messaging API Admin** (nothing broader).
3. Create a JSON key and store it as the secret `FCM_SERVICE_ACCOUNT_JSON` in the content repository (not this one). Rotate it yearly.

## CI

CI builds without Firebase by default. To build with Firebase in GitHub Actions, store the file's contents in a repository secret (for example `GOOGLE_SERVICES_JSON`) and add a step before the build:

```yaml
- name: Add Firebase config
  if: ${{ secrets.GOOGLE_SERVICES_JSON != '' }}
  run: echo '${{ secrets.GOOGLE_SERVICES_JSON }}' > app/google-services.json
```

## Hosting the content bundle

The plan serves the content bundle from Firebase Hosting (Blaze plan with a US$10 budget alert). Once a bundle is deployed, set `upng.contentBaseUrl` to its folder, for example `https://<project>.web.app/v1/`. See [content.md](content.md).
