# Dict_Drive project state

## Active branch
`feature/dict-drive-branding`

## Public share channel feature

Implemented in the current branch:
- Create a separate public Telegram channel with the signed-in user's TDLib session; no bot or server.
- Persist its chat ID and public username.
- Discover the channel using the `#dictdrive-public-share` marker.
- Preserve the public-share marker and username in the refreshed channel list.
- Register it as a separate drive. The private storage drive remains unchanged.
- User switches to the public drive before uploading files to publish; uploads go directly to the selected channel.
- Share selected files already in the public channel using a Dict_Drive custom URI plus a Telegram HTTPS fallback.
- Android receives the URI and navigates to the existing native preview screen.
- The preview resolves the public username through TDLib, fetches the message, and creates an in-memory read-only `DriveFile` model; it does not create a fake database row.
- The shared preview supports the normal content resolver, streaming path, and direct Telegram document download.
- Confirm public access before copying links; reject encrypted files and guard local mutation actions for shared previews.
- Reject mixed public/private selections and public-channel entries without message IDs instead of silently falling back to local sharing.
- Require every selected local file to exist and be readable before emitting a local share request; partial local shares are rejected.
- Public-share downloads now pass through the preview resolver's managed cache path. The in-memory preview model keeps a stable app-cache path rather than a transient TDLib download path, and its synthetic ID uses filesystem-safe separators.

## Public share channel uniqueness
- The app now exposes the create-public-share action only while no public share channel is registered.
- The repository rejects a second public share channel creation whenever a saved public-channel reference exists, even if its local database row is missing.
- If assigning the requested username fails after channel creation, Android and desktop now call TDLib `DeleteSupergroup` to remove the newly created channel and release its username, rather than merely removing a local chat entry.

## Known limitations / not yet verified
- The custom URI currently requires Android and Dict_Drive installed, plus a signed-in Telegram session that can access the public channel.
- Verified HTTPS App Links and a browser fallback are not configured.
- Android and desktop compile/tests have not been run for these changes. The repository has a PR test workflow, but the latest branch currently has no recorded Actions runs.
- No successful APK build has been produced or verified for this feature.
- Test with a real Telegram account: channel creation, username availability errors, channel rediscovery, direct uploads to the selected public drive, link hand-off between devices, previewing images/PDFs/documents, and media streaming.


## Latest build-enablement pass (2026-12-28)
- Updated the PR build workflow so the Android debug job runs after the test job succeeds on pull requests; Windows/Linux/macOS packaging remains gated behind the existing `build` label.
- Hardened Android public-share URI parsing to accept exactly the `/public` path, rejecting extra path segments.
- Static review confirmed the public-share `DriveFile` construction matches the current model fields, `RemoteDocument` fields, and `FileCategory.fromMimeType` signature; the shared UI Koin module registers `PreviewViewModel` through constructor injection.
- Build remains blocked from verification: GitHub Actions API currently reports zero workflow runs and zero commit status checks for the latest commit. The workflow file exists in the branch, but the Actions workflow API endpoint returns 404. No APK artifact is available yet.

## Guardrails
- Do not add a bot or external backend.
- Do not copy/move files from the private drive to the public drive.
- Keep the private storage channel and its data intact.
- Keep the public-channel privacy warning visible.
- Do not claim build/test success without actual CI or local results.

### Public-share preview cache pass (2026-12-29)
- Explicit downloads of public-channel files now use `PreviewContentResolver.fetchPublicShare`, which copies the Telegram download into Dict_Drive's managed preview cache and registers it as a preview cache entry.
- The in-memory public preview is updated to the app-managed cache path, so later PDF/image/text/media preview resolution does not depend on a transient TDLib cache path.
- Synthetic public-share IDs now use hyphens rather than colon separators to avoid invalid filename characters on desktop filesystems.
- Static review confirms the resolver's normal local preview dispatch handles the managed copy. No Android/Desktop compile, automated test, real Telegram account hand-off, or device playback/PDF test has run; no APK is available.

### Public-share target validation (2026-12-29)
- Android and desktop now reject public usernames that resolve to Telegram users or bots; the resolved TDLib chat must be a supergroup channel before a shared message can be fetched.
- This is a static source change only; it has not been compiled or tested against a live Telegram account.
