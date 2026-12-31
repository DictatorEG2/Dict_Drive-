# Dict_Drive HTTPS sharing

## Approved architecture

- User-facing links are HTTPS URLs owned by Dict_Drive: `https://<firebase-hosting-domain>/s/<share-token>`.
- Android verified App Links open the matching share directly in Dict_Drive when the app is installed and the signing certificate is registered in `/.well-known/assetlinks.json`.
- If the app is not installed, Firebase Hosting serves a branded web fallback page. The page displays safe file metadata and links to the app installation page.
- Telegram remains the file-storage transport. Firebase stores only small share records and serves the landing page; file bytes are never uploaded to Firebase.
- A share record identifies the Telegram public-share channel and message, file name/type/size, creation/expiry metadata, and optional use limit.
- Encrypted files are not eligible for public sharing. A share is created only for a file already uploaded to the public Telegram drive; sharing must not silently copy a private file or upload it.
- Keep the existing private Telegram drive and its contents unchanged. The old `dictdrive://` and `t.me` links are not the copied public share URL.

## Share record lifecycle

1. User selects an already-published file and chooses Share.
2. Dict_Drive creates a random, unguessable token and writes a share record to Firestore using Firebase Authentication (anonymous sign-in).
3. The app copies only the HTTPS URL to the clipboard.
4. Recipient opens the URL. Android App Links route it into the app if installed; otherwise Hosting displays the fallback page.
5. The fallback page currently reads the share record and hands its validated Telegram public-channel/message target to the app's existing internal launch handler. Direct HTTPS token resolution inside Android is still pending.
6. The file preview remains read-only. The Telegram file itself is not proxied through Firebase.

## Security and limitations

- Firestore rules must deny listing and deletion, validate the share-record schema, and restrict record creation/update to authenticated app sessions.
- Share tokens must be generated with a cryptographically secure random source and must not contain Telegram identifiers.
- Expiry and use limits must be checked when resolving a link, not only when rendering the web page.
- A use limit is an access/open limit unless a later product decision defines a more precise download event. The app must increment usage atomically.
- Firebase Hosting's default `.web.app` domain is HTTPS, but the exact project domain is chosen during Firebase project creation.
- Android App Links will not be verified until the exact Hosting domain and the SHA-256 fingerprint of the app's actual signing certificate are placed in `assetlinks.json`.
- Firebase project configuration and the app signing fingerprint are deliberately not guessed or committed as secrets.
- This implementation is not ready to claim as working until the Firebase project is configured, Android integration is built, Hosting is deployed, App Links are verified, and a real cross-device test passes.

## Implementation plan

- [x] Approve Firebase Hosting + Firestore share-record architecture; keep Telegram as file storage.
- [x] Add Hosting routing scaffold for `/s/<token>`.
- [x] Add Firestore security-rule scaffold.
- [ ] Create Firebase project and register the Android application `com.drdisagree.teledrive`.
- [ ] Add the generated Android Firebase configuration and web public config.
- [ ] Add Android Firebase Auth/Firestore integration and anonymous sign-in.
- [ ] Replace custom URI/Telegram fallback generation with HTTPS share-record creation.
- [ ] Resolve HTTPS tokens in-app, enforce expiry/use limits, and open the existing read-only preview.
- [x] Connect the fallback page's Open in Dict_Drive button to the existing public-share launch handler without changing the copied HTTPS URL.
- [ ] Add the verified Android App Links association file using the real signing certificate fingerprint.
- [ ] Deploy Hosting and Firestore rules.
- [ ] Build and test on Android; verify installed-app and browser-fallback paths on two devices.

## Legacy implementation

The previous public Telegram-channel implementation remains in the codebase as an intermediate state. It is not the final sharing experience: it currently emits a custom URI and Telegram URL and has no verified HTTPS App Links or browser fallback. Do not present those links as satisfying the approved HTTPS-sharing requirement.
