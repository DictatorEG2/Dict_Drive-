# Dict_Drive in-app file sharing links

## Goal

A Dict_Drive share link identifies the original Telegram-backed file. It is not a Telegram message URL, a copied file, a ZIP archive, or an upload to another service.

## Proposed local link contract

`dictdrive://share/file?chat=<telegram-chat-id>&message=<telegram-message-id>`

- `chat` and `message` are required positive Telegram identifiers.
- The app must validate both values before attempting a Telegram lookup.
- The receiving app must resolve the reference with TDLib's `getDocument(chatId, messageId)`.
- A valid Telegram message is not sufficient by itself: the receiving account must have permission to access that chat/message.
- A missing message, inaccessible private channel, or unsupported media type must produce a clear in-app error.

## Important implementation constraints

1. A recipient's local database does not contain the sender's DriveFile ID. The receiving flow must build a temporary preview model from the resolved RemoteDocument; navigating to the ordinary local `Route.Preview(fileId)` is not sufficient.
2. The current preview resolver expects a DriveFile and uses the recipient's local Drive key for encrypted content. A link containing only chat/message identifiers cannot transfer or bypass that key.
3. Until a secure key-sharing design exists, encrypted files must not be advertised as shareable through this link. Do not put encryption keys in query parameters or ordinary share text.
4. This custom scheme can open Dict_Drive when installed, but it is not a universal HTTPS link. A verified HTTPS Android App Link requires a real domain controlled by the app owner and a hosted `/.well-known/assetlinks.json`; no domain is assumed by this project.
5. No backend, file duplication, Telegram bot, or channel migration is required for the basic reference-link design.

## Current codebase findings

- Android's `MainActivity` currently handles Android file-share intents and notification targets, but does not parse `intent.data` as a Dict_Drive share link.
- `AndroidManifest.xml` does not currently register a `dictdrive` URI intent filter.
- `TelegramClient.getDocument(chatId, messageId)` already exists.
- `RemoteDocument` already carries the Telegram chat ID, message ID, remote file ID, filename, MIME type, size, and thumbnail.
- `PreviewContentResolver` currently accepts a `DriveFile`, not a `RemoteDocument`.
- The existing file-share action is local-file/ZIP oriented. It must be changed for this feature rather than silently reusing that path.

## Safe implementation order

1. Add a validated share-link builder/parser and unit tests.
2. Add Android URI registration and pass parsed targets through the app lifecycle.
3. Add a dedicated shared-file route that resolves `RemoteDocument` through TDLib and presents it without requiring a local database row.
4. Add a text-share action that sends the generated Dict_Drive URI.
5. Handle access failures and encrypted-file restrictions explicitly.
6. Add verified HTTPS App Links only after a real domain is configured.

## Status

This document records the verified integration contract and blockers. It does not claim that share links are already generated, opened, or tested in the app.
