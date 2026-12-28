# Dict_Drive public-channel sharing

## Current behavior

Dict_Drive can create a second Telegram channel for public sharing. The channel is separate from the private storage drive and is marked with `#dictdrive-public-share` so the app can rediscover it after a local index rebuild.

- The user chooses a channel title and public Telegram username.
- TDLib creates the channel from the signed-in user's Telegram account and assigns the username. No bot or external backend is involved.
- The new channel is registered as a separate drive. The user switches to it before uploading files they intend to publish.
- Uploads go directly to the currently selected drive. Dict_Drive does not move or copy files from the private storage channel into the public channel.
- For files already stored in the configured public channel, the Share action copies their Telegram public message links (`https://t.me/<username>/<message-id>`) after a public-access confirmation.
- Encrypted files are rejected by this link-sharing path because recipients do not have the private drive's encryption key.

## Privacy warning

A public channel is not private. Anyone who has the channel link or a message link can view content posted there. The app warns during channel creation and again before copying a public file link.

## Important limitation

The current MVP copies a Telegram public message URL. It opens the Telegram public message, not a Dict_Drive in-app preview. The earlier custom URI proposal,

`dictdrive://share/file?chat=<telegram-chat-id>&message=<telegram-message-id>`

is not implemented as a receiving flow. Android's `MainActivity` still needs URI parsing, and the app needs a dedicated shared-file preview that resolves a `RemoteDocument` without requiring a local `DriveFile` row. Do not present the custom URI as working until that flow is implemented and tested.

## Constraints

1. No Telegram bot, server, file copy, cross-channel transfer, or duplicate upload is part of this feature.
2. A file must already be posted in the public share channel before a public message link can be shared.
3. Files uploaded while the public share drive is active are published directly to that channel. The user must switch back to the private drive for private uploads.
4. A public message link only works while the channel and message remain available and public.
5. Encrypted files must not be shared using ordinary public Telegram links.

## Implementation status

- [x] Create public channel through the signed-in TDLib account.
- [x] Store public channel ID and username in device preferences.
- [x] Rediscover owned public share channels by their description marker.
- [x] Register the public channel as a separate drive without switching away from the private drive.
- [x] Generate Telegram message links for files already in that public channel.
- [x] Show public-access warnings and reject encrypted-file link sharing.
- [ ] Add Dict_Drive custom-link receiving and in-app preview.
- [ ] Run Android and desktop compile/tests and verify on a real Telegram account.
