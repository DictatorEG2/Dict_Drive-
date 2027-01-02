# Firebase setup for Dict_Drive sharing

Use the Firebase **Spark (no-cost) plan**. Do not enable billing or create paid resources for this setup.

## 1. Create the Firebase project

1. Open https://console.firebase.google.com/ and create a project named for Dict_Drive.
2. Google Analytics is not required.
3. In **Build → Firestore Database**, create the default database in Production mode. Choose a nearby location; the database location cannot be changed later.
4. In **Build → Authentication → Sign-in method**, enable **Anonymous** sign-in.
5. In **Project settings → General**, register an Android app with package name `com.drdisagree.teledrive`.
6. Download the Android `google-services.json` file.
7. Add a Web app in the same Firebase project and copy its `projectId` and `apiKey` into `website/share-config.js`. These are public web-client configuration values, not server credentials.

## 2. Send the setup files/values

Provide:
- The downloaded `google-services.json` file.
- The Firebase project ID.
- The Firebase Web API key.
- The SHA-256 fingerprint of the certificate that signs the APK you intend to distribute.

Do not send passwords, private keys, keystore files, or keystore passwords. The SHA-256 fingerprint is public certificate metadata.

## 3. Deploy the web files and Firestore rules

After the project values are configured, deploy from the repository root with Firebase CLI:

```sh
firebase login
firebase use --add
firebase deploy --only hosting,firestore:rules
```

The final public link domain will be the Hosting domain shown by Firebase, usually `<project-id>.web.app`.

## 4. App Links verification

The file `website/.well-known/assetlinks.json` will be generated with:
- package name `com.drdisagree.teledrive`
- the exact SHA-256 certificate fingerprint supplied above

Do not publish an empty or guessed fingerprint. Until the domain association is valid and verified on Android, a URL may open in the browser instead of the app.

## Notes

- Keep the project on Spark; this design does not require Cloud Functions.
- Firebase stores share metadata only. Telegram continues to store the actual files.
- The installation link on the fallback page must point to a real public Dict_Drive APK/release before public launch.
