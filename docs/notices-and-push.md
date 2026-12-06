# Notices and push notifications

Phase 2 of the [technical plan](https://claude.ai/artifact/4sCmz6MzSLahghRKZiovWH). Notices are part of the content bundle, so they work offline like everything else. Pushes are optional: they only tell the phone that a notice exists.

## How it fits together

1. An editor adds a notice to `notices.json` in the content source (for now `seed-content/notices.json`; later the `upng-hub-content` repo).
2. The publish workflow validates and builds the bundle, deploys it, then runs `scripts/push_notices.py`, which sends one FCM message per new notice marked `"push": true`.
3. Phones subscribed to the notice's topic get the push. The app shows a notification on the **Urgent** channel (sound) or the **Notices** channel (quiet) and schedules a sync, so the notice is on the phone before the student taps it.
4. Tapping opens `upnghub://notice/{id}`. If the notice still isn't on the phone (the sync hasn't run yet), the notice screen syncs right away and then shows it.

Every other phone picks the notice up at its next sync (on open if the last one is over 6 hours old, on pull to refresh, and every 12 hours in the background).

## Notice fields

| Field | Required | Meaning |
|---|---|---|
| `id` | yes | Unique, stable, URL-safe. Used in links and push dedupe. Never reuse one. |
| `title` | yes | Short headline. Also the push title. |
| `body` | yes | Markdown. Links may be `https://` or in-app `upnghub://` links. |
| `publishedAt` | yes | ISO-8601 instant, for example `2027-01-15T00:00:00Z`. Newest first in the app. |
| `expiresAt` | no | After this the notice is hidden from lists (it still opens from a link). |
| `category` | no | `general` (default), `academic`, `registration`, `fees`, `exams`, `events`, `campus`, `app`. Drives the filter chips. |
| `pinned` | no | Shown first in the list and on Home. |
| `urgent` | no | Red banner in the app; push uses the Urgent channel and high FCM priority. |
| `source` | no | Who issued the original, for example `UPNG Registrar`. |
| `sourceUrl` | no | `https://` link to the official notice ("Read the official notice" button). Strongly recommended: the app is unofficial. |
| `links` | no | List of `{ "title", "url" }` buttons (attachments, forms, guides). |
| `push` | no | Pipeline only: send a push when first published. |
| `pushTopic` | no | Pipeline only: `all` (default), `campus-waigani`, `campus-taurama`, `first-year`, `postgraduate`. |
| `pushText` | no | Pipeline only: notification text. Default is the start of `body`. |

`scripts/build_seed.py` validates these and keeps only notices from the last 180 days in the bundle.

## Topics and alert settings

Every install subscribes to `all` by default. Students can turn that off and opt in to the other topics under **Notices › Alert settings** (also in **More › Notice alerts**). The app keeps FCM in step with those choices and retries failed subscriptions on the next launch. It never sends the FCM token anywhere.

To add a topic, add it to `PushTopic` in `core/model` (with labels in `feature/notices`) and to `PUSH_TOPICS` in both scripts. That needs an app release.

On Android 13 and later, the app asks for notification permission once, after the student has read their first notice, never on first launch.

## Push message format

Data message, all values strings:

```json
{
  "message": {
    "topic": "all",
    "data": { "noticeId": "fees-deadline-s1-2027", "title": "…", "body": "…", "urgent": "false" },
    "android": { "priority": "normal", "ttl": "86400s", "collapse_key": "fees-deadline-s1-2027" }
  }
}
```

Optional `link` (an `upnghub://` URL) opens something other than the notice.

## Publish workflow step

In the content repo's `publish.yml`, after the deploy step. The sent list lives in Firebase Hosting next to the manifest, so every run sees what earlier runs sent:

```yaml
      - name: Push new notices
        env:
          GOOGLE_APPLICATION_CREDENTIALS: ${{ runner.temp }}/fcm-sa.json
        run: |
          echo '${{ secrets.FCM_SERVICE_ACCOUNT_JSON }}' > "$GOOGLE_APPLICATION_CREDENTIALS"
          pip install google-auth requests
          curl -fsS https://<project>.web.app/v1/pushed-notices.json -o sent.json || echo '[]' > sent.json
          python3 scripts/push_notices.py --notices public/v1/notices.*.json \
            --sent sent.json --sent-out public/v1/pushed-notices.json --project-id <project>
      - name: Record pushed notices
        if: always()
        run: firebase deploy --only hosting --non-interactive   # uploads pushed-notices.json
```

Use a workflow `concurrency` group so two publishes never run at once. Try it first with `--dry-run`, which prints the messages and sends nothing.

Duplicate protection, in layers: the sent list stops a re-run from sending again; `collapse_key` lets FCM replace an undelivered duplicate; and the app uses one notification id per notice, so a repeat replaces the earlier notification instead of adding a second.

## Emergency notice from the Firebase console

If the pipeline is down: **Firebase console › Messaging › New campaign › Notifications**.

1. Title and text: the notice.
2. Target: **Topic** `all` (or another topic).
3. Additional options › Android notification channel: `urgent` for sound, or leave empty for the quiet `general` channel.
4. Additional options › Custom data: key `noticeId`, value the notice id, once the notice is published in the bundle. Without it, tapping opens the Notices tab.

Then add the notice to the content as usual (with `"push": false`, since it was already sent), so it appears in the app.

## Testing on a phone

1. Set up Firebase (see [firebase-setup.md](firebase-setup.md)) and install a debug build.
2. Open a notice, accept the alert prompt, and check **Notices › Alert settings** shows "Notices for all students" on.
3. Send a console test message to topic `all` with custom data `noticeId` = `welcome-notices`. Tapping it should open that notice.
4. Without Firebase: `adb shell am start -a android.intent.action.VIEW -d "upnghub://notice/welcome-notices" app.upnghub.debug` checks the deep link.

The phase 2 gate in the plan: a test notice reaches a test phone within 5 minutes of merge, and re-running the workflow sends no duplicate.
