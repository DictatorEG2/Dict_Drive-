# Dict_Drive project state

## Active branch
`feature/dict-drive-branding`

## Approved direction: permanent Dict_Drive HTTPS sharing

- User-facing links are permanent HTTPS URLs: `https://dictdrive-cfa73.web.app/s/<random-token>`.
- Firebase Hosting serves the fallback page; Firestore stores share metadata only.
- Telegram remains the file-storage transport. Never upload file bytes to Firebase.
- Share only files already uploaded to the configured public Telegram drive.
- Encrypted files and mixed private/public selections remain excluded.
- Keep the existing private Telegram drive and its contents unchanged.
- Expiry dates, use limits, usage counters, and revocation controls are out of scope.
- Do not copy `dictdrive://` or `t.me` as the user-facing share link.

## Firebase project supplied by the user

- Project ID: `dictdrive`
- Hosting site: `dictdrive-cfa73`
- Hosting domain: `https://dictdrive-cfa73.web.app`
- Firestore location: `europe-southwest1`
- Billing: Spark (no-cost); do not enable Blaze.
- Anonymous Authentication: enabled.
- Android package: `com.drdisagree.teledrive`
- Android and Web app registrations and public Web config have been supplied.

## Current implementation status

- [x] Hosting route scaffold for `/s/<token>`.
- [x] Branded Arabic/English fallback page.
- [x] Firebase Web config added.
- [x] Firestore rules simplified to permanent public share records only; list/update/delete denied.
- [x] Fallback page no longer checks expiry or use limits.
- [x] Public Telegram channel username is displayed as a clickable `t.me/<username>` link in the storage-channel list when the public drive is configured.
- [x] Telegram contact/channel shortcut remains available under Settings → About; it currently points to `https://t.me/Dictator_EG`.
- [x] Fallback page hands a validated Telegram public-channel/message target to the existing internal app URI.
- [ ] Android Firebase Auth and Firestore integration.
- [ ] Generate cryptographically random permanent share tokens and create records from the app.
- [ ] Resolve HTTPS tokens directly inside the app and open the existing read-only preview.
- [ ] Add verified Android App Links association using the real signing-certificate SHA-256 fingerprint.
- [ ] Deploy Hosting and Firestore rules.
- [ ] End-to-end test on two devices.

## Build status

- Latest confirmed Android debug APK build before the permanent-only cleanup: successful, run `52901038828`, artifact `Dict-Drive-Android-debug`.
- Latest confirmed repository test/build workflow before the permanent-only cleanup: successful, run `52901044302`.
- The cleanup commits have not yet been rebuilt or retested.
- No official GitHub Release is published; the debug artifact is not a production release.

## Guardrails

- No Telegram bot.
- No private-to-public copy or implicit upload.
- No changes to the private storage channel or its contents.
- Do not change applicationId/package name, database identity, or signing keys.
- Preserve all existing app languages and RTL/LTR support.
- Never commit private credentials or invent a signing fingerprint.
- Do not claim build, deployment, or end-to-end success without actual results.
