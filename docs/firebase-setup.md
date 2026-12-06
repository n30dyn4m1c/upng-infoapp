# Firebase setup

Phase 1 uses Firebase only for **Crashlytics** (crash reports). Later phases add Cloud Messaging (notices, phase 2), and Auth + Firestore (native surveys, phase 3). The app builds and runs without any of it.

## How the build handles a missing config

`app/build.gradle.kts` checks for `app/google-services.json`:

- **Missing** (the default): the Google Services and Crashlytics Gradle plugins are not applied, `BuildConfig.FIREBASE_CONFIGURED` is `false`, and Firebase never initialises, so Crashlytics does nothing.
- **Present**: both plugins are applied and Crashlytics starts reporting.

`app/google-services.json` is in `.gitignore`. It is not a secret in the strict sense, but keeping it out of Git lets each environment use its own Firebase project.

## Create the project

1. Create a Firebase project in the [Firebase console](https://console.firebase.google.com/). Per the plan, create it under a shared organisation account with at least two owners.
2. Add an **Android app** with package name `app.upnghub`. Add a second app with `app.upnghub.debug` if you want crash reports from debug builds.
3. Download `google-services.json` and put it at `app/google-services.json`.
4. In the console, open **Crashlytics** and enable it.
5. Build and run. Force a test crash once to confirm reports arrive.

## CI

To build with Firebase in GitHub Actions, store the file's contents in a repository secret (for example `GOOGLE_SERVICES_JSON`) and add a step before the build:

```yaml
- name: Add Firebase config
  if: ${{ secrets.GOOGLE_SERVICES_JSON != '' }}
  run: echo '${{ secrets.GOOGLE_SERVICES_JSON }}' > app/google-services.json
```

## Hosting the content bundle

The plan serves the content bundle from Firebase Hosting (Blaze plan with a US$10 budget alert). Once a bundle is deployed, set `upng.contentBaseUrl` to its folder, for example `https://<project>.web.app/v1/`. See [content.md](content.md).
