# Dict_Drive project state

## Active branch
`feature/dict-drive-branding`

## Public share channel feature

Implemented in the current branch:
- Create a separate public Telegram channel with the signed-in user's TDLib session; no bot or server.
- Persist its chat ID and public username.
- Discover the channel using the `#dictdrive-public-share` marker.
- Preserve the public-share marker and username in the refreshed channel list (the refresh result previously dropped this UI metadata; corrected in the latest commit).
- Register it as a separate drive. The private storage drive remains unchanged.
- User switches to the public drive before uploading files to publish; uploads go directly to the selected channel.
- Share selected files already in the public channel by copying their `https://t.me/<username>/<message-id>` links.
- Confirm public access before copying links; reject encrypted files.

## Known limitations / not yet verified
- Public message links open Telegram, not a Dict_Drive in-app preview. The `dictdrive://` receiving flow is not implemented.
- Android and desktop compile/tests have not been run for these changes. The repository has a PR test workflow, but the latest branch currently has no recorded Actions runs.
- No successful APK build has been produced or verified for this feature.
- Test with a real Telegram account: channel creation, username availability errors, channel rediscovery, direct uploads to the selected public drive, and message-link sharing.

## Guardrails
- Do not add a bot or external backend.
- Do not copy/move files from the private drive to the public drive.
- Keep the private storage channel and its data intact.
- Keep the public-channel privacy warning visible.
- Do not claim build/test success without actual CI or local results.
