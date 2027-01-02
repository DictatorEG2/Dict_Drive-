# Firebase Hosting deployment

The Dict_Drive share fallback site is hosted on the Firebase Hosting site
`dictdrive-cfa73` in Firebase project `dictdrive`.

## One-time GitHub setup

1. In Firebase Console, open project **DictDrive** → Project settings → Service accounts.
2. Create a dedicated service account for deployment with only the permissions required to deploy Firebase Hosting. Do not use the Firebase Admin SDK private key from the Android app.
3. Create a JSON key for that deployment service account and store it as a GitHub Actions repository secret named:
   `FIREBASE_SERVICE_ACCOUNT_DICTDRIVE`
4. Keep the secret private. Never commit the JSON key to this repository or put it in the Android app.

## Deploy

Open GitHub → Actions → **Deploy Dict_Drive share website** → Run workflow.
Choose branch `feature/dict-drive-branding` until the approved changes are merged. The workflow is manual-only and deploys the static `website/` directory to the live Hosting site.

Expected site:
`https://dictdrive-cfa73.web.app`

## Important

- This workflow deploys Hosting only. It does not deploy Firestore rules.
- Firestore rules must be reviewed and deployed separately before enabling real user sharing.
- The current Android App Links association still needs the SHA-256 fingerprint of the certificate that signs the distributed APK.
- A successful Hosting deployment does not mean Android deep links, share creation, use limits, or Telegram file retrieval have passed end-to-end tests.
- Keep the Firebase project on the Spark plan. Do not enable billing for this workflow.
