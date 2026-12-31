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
- [x] Removed the old donation/developer entries from all 19 common UI locale string files; the About screen and AppLinks no longer show the original developer identity or donation link.
- [x] Android Firebase anonymous Auth REST sign-in and Firestore REST write integration added.
- [x] Generate 192-bit cryptographically random permanent share tokens and create Firestore records from the app's public-file share flow.
- [x] Restrict the Files screen share action to files already stored in the configured public channel; private files and folders are rejected with a clear message and never fall back to local-file sharing.
- [x] After confirmation, copy generated HTTPS links and open the Android system share sheet with the link text.
- [ ] Verify Firebase rules are deployed and the live Firestore write succeeds (not yet confirmed).
- [x] Resolve incoming HTTPS share tokens in the Android app through the public Firestore read-only record and route them to the existing public-share preview destination.
- [ ] Verify Android App Links automatically using the real release signing-certificate SHA-256 fingerprint; the HTTPS intent filter is present but is not marked `autoVerify` until that fingerprint is available.
- [ ] Add verified Android App Links association using the real signing-certificate SHA-256 fingerprint.
- [ ] Deploy Hosting and Firestore rules; the GitHub service-account secret is not confirmed as configured.
- [ ] End-to-end test on two devices, including HTTPS fallback and app opening.

## Branding cleanup

- [x] Removed Buy Me a Coffee and inherited developer rows from the About screen.
- [x] Removed the funding file and inherited donation/upstream release badges from the English and translated README files.
- [x] Removed inherited donation/developer string resources from all 19 UI locales.
- [x] Updated repository, release, and issue links to the Dict_Drive repository.
- Technical package and source namespaces remain unchanged (`com.drdisagree.teledrive`) to preserve installation identity and existing app data. Existing third-party license notices are retained.

## Build status

- Latest confirmed Android debug APK build before the permanent-only cleanup: successful, run `52901038828`, artifact `Dict-Drive-Android-debug`.
- Latest confirmed repository test/build workflow before the permanent-only cleanup: successful, run `52901044302`.
- The Firebase sharing and branding changes are awaiting GitHub Actions build/test results.
- No official GitHub Release is published; the debug artifact is not a production release.

## Guardrails

- No Telegram bot.
- No private-to-public copy or implicit upload.
- No changes to the private storage channel or its contents.
- Do not change applicationId/package name, database identity, or signing keys.
- Preserve all existing app languages and RTL/LTR support.
- Never commit private credentials or invent a signing fingerprint.
- Do not claim build, deployment, or end-to-end success without actual results.
