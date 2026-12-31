# Dict_Drive project state

## Active branch
`feature/dict-drive-branding`

## Current approved direction: Dict_Drive HTTPS sharing

The user approved a Dict_Drive-owned HTTPS share URL backed by Firebase Hosting and Firestore share records. Telegram remains the file-storage transport; Firebase must never receive the file bytes.

- Desired copied link shape: `https://<firebase-hosting-domain>/s/<random-token>`.
- Installed Android app: verified HTTPS App Link opens the file inside Dict_Drive.
- App not installed: Firebase Hosting serves a branded fallback page with an installation path.
- Share records refer to a Telegram public-share channel/message and contain only metadata and access-policy fields.
- Sharing is available only for files already uploaded to the public Telegram drive. No implicit private-to-public copy or upload.
- Encrypted files remain excluded.
- The private Telegram drive and its contents must remain unchanged.
- Do not copy `dictdrive://` or `t.me` as the user-facing share link.

### Current implementation status
- [x] Firebase Hosting route scaffold for `/s/<token>`.
- [x] Firestore security-rule scaffold.
- [x] Firebase project/configuration supplied by user (project `dictdrive`, Hosting site `dictdrive-cfa73`, Firestore `europe-southwest1`, Anonymous Auth enabled, Android and Web app registrations supplied).
- [ ] Android Firebase Auth and Firestore integration.
- [ ] HTTPS link creation and in-app token resolution.
- [x] Fallback page now converts a validated Firestore share record into the existing app's `dictdrive://share/public` launch URI; the copied URL remains HTTPS.
- [x] Replaced the fallback's broken `/releases/latest` destination with the valid Releases page; the GitHub API currently reports no published latest release, so a downloadable APK is not yet available there.
- [ ] Verified Android App Links association using the real signing-certificate SHA-256 fingerprint.
- [ ] Hosting deployment and end-to-end cross-device verification.

### Required setup values
- Firebase project ID / Hosting domain.
- Firebase Android app configuration for package `com.drdisagree.teledrive`.
- Firebase web app public configuration for the fallback page.
- SHA-256 fingerprint of the certificate used to sign the installable APK.

Never invent these values, commit private credentials, or claim App Links are verified without testing.

## Previous public Telegram-channel implementation (intermediate only)

The branch currently contains a separate public Telegram channel feature:
- Creates and registers a public Telegram channel using the signed-in user's TDLib session.
- User switches to that drive before uploading files they intend to publish.
- Public-share previews resolve a Telegram channel/message and use a read-only in-memory file model.
- Encrypted files and mixed public/private selections are rejected.
- The old Share action currently emits a `dictdrive://` URI plus a `t.me` fallback. This is not the final approved user-facing link and must be replaced by HTTPS share records.

## Guardrails

- No Telegram bot.
- Do not copy/move files from the private drive to the public drive.
- Keep the private storage channel and its data intact.
- Keep the public-channel privacy warning visible.
- Do not change applicationId/package name, database identity, or signing keys.
- Preserve all existing app languages and RTL/LTR support.
- Do not claim build/test/deployment success without actual results.

## Latest build-enablement pass

- Android build workflow was adjusted to handle an absent release keystore without attempting to decode an empty secret.
- A previous Android Actions build completed successfully, but that does not verify the HTTPS sharing feature.
- No end-to-end Firebase or real Telegram cross-device test has been performed for HTTPS sharing.
- The Android APK workflow run associated with the share-page change was cancelled; no artifact was produced by that run.
