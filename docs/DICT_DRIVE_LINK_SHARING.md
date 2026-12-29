# Dict_Drive public-channel sharing

## Current behavior

Dict_Drive can create a second Telegram channel for public sharing. The channel is separate from the private storage drive and is marked with `#dictdrive-public-share` so the app can rediscover it after a local index rebuild.

- The user chooses a channel title and public Telegram username. If Telegram rejects the username after creating the channel, the app deletes that newly created supergroup/channel through TDLib instead of leaving an orphaned public channel.
- TDLib creates the channel from the signed-in user's Telegram account and assigns the username. No bot or external backend is involved.
- The new channel is registered as a separate drive. The user switches to it before uploading files they intend to publish.
- Uploads go directly to the currently selected drive. Dict_Drive does not move or copy files from the private storage channel into the public channel.
- For files already stored in the configured public channel, Share copies a Dict_Drive URI: `dictdrive://share/public?channel=<username>&message=<message-id>`.
- Android registers this URI scheme. Opening the link routes to the native preview, resolves the public channel username through the signed-in TDLib session, verifies that the resolved Telegram chat is a channel (not a user or bot), fetches the Telegram message, and builds an in-memory read-only file model. It does not insert a fake file into the user's local database.
- Encrypted files are rejected by the public-link sharing path because recipients do not have the private drive's encryption key.
- A selection that mixes public-channel files with files from another channel, or contains a public-channel file without a Telegram message ID, is rejected rather than silently falling back to a local-file share.
- Opening a public file resolves the exact channel/message and uses an in-memory, read-only model. Explicit downloads are copied into Dict_Drive's managed preview cache instead of retaining TDLib's temporary file path; normal preview rendering then handles PDFs, images, text and media using the app-managed copy.
- Local-file sharing is all-or-nothing: every selected file must have a readable local file before the share request is emitted. The app never silently shares only the locally available subset.
- The receiving preview can stream media or use the normal preview resolver. If a full download is requested, it downloads the Telegram document directly and attaches the resulting local path to the in-memory preview model.

## Privacy warning

A public channel is not private. Anyone who has the channel link or a message link can view content posted there. The app warns during channel creation and again before copying a public file link.

## Link compatibility

The in-app share URI is an Android custom scheme. The recipient needs Dict_Drive installed and must be signed in to a Telegram account that can access the public channel. The copied text also includes a Telegram HTTPS fallback for people without Dict_Drive. A verified HTTPS App Link and a browser fallback page are not configured yet, so do not describe the custom URI as a universal web link.

## Constraints

1. No Telegram bot, server, file copy, cross-channel transfer, or duplicate upload is part of this feature.
2. A file must already be posted in the public share channel before a public message link can be shared.
3. Files uploaded while the public share drive is active are published directly to that channel. The user must switch back to the private drive for private uploads.
4. A public message link only works while the channel and message remain available and public.
5. Encrypted files must not be shared using ordinary public Telegram links.
6. The in-app shared preview is read-only; it must not rename, delete, favorite, archive, or otherwise mutate a local file record.

## Implementation status

- [x] Create public channel through the signed-in TDLib account.
- [x] Store public channel ID and username in device preferences.
- [x] Rediscover owned public share channels by their description marker.
- [x] Register the public channel as a separate drive without switching away from the private drive.
- [x] Generate Dict_Drive custom share URIs plus Telegram HTTPS fallback links for files already in that public channel.
- [x] Receive Android custom URIs and navigate to an in-app preview.
- [x] Resolve public channel usernames and fetch the shared Telegram message without a local database row.
- [x] Guard the shared preview against local-file mutation actions.
- [ ] Add verified HTTPS App Links and a web fallback page.
- [ ] Run Android and desktop compile/tests and verify on a real Telegram account.
