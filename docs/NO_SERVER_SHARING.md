# Dict_Drive no-server sharing

## Decision

Dict_Drive will not add a VPS, hosted API, database, Cloudflare Worker, Supabase project, or other remote service for sharing.

Only sharing behavior that can be performed and verified directly by the installed apps and the operating system is in scope.

## What works without a server

- A user can select a file that has a local copy on the device and invoke Android's system share sheet.
- The receiving device can accept the shared file in Dict_Drive through the existing Android `ACTION_SEND` / `ACTION_SEND_MULTIPLE` import flow, provided Dict_Drive is installed and selected as the receiving app.
- Files that exist only in the user's private Telegram drive must first be downloaded/made available locally before this local sharing flow can share them.
- No public Telegram channel is used as a sharing destination.

## What is deliberately not promised

Without a trusted online coordinator or a direct peer-to-peer connection protocol, Dict_Drive cannot guarantee a reusable internet URL that:
- opens the owner's private Telegram file for an unrelated recipient;
- can be revoked centrally;
- expires at a trusted time; or
- enforces a global maximum number of opens/downloads.

A URL containing a Telegram message identifier is not sufficient authorization to read a private channel. An app deep link can open Dict_Drive, but it cannot grant the recipient access to the owner's Telegram account or private channel.

## Scope limits

- This implementation is a local share-sheet transfer, not a permanent/temporary share-link system.
- Folder sharing is not included in this no-server scope. It must not be represented as implemented until a tested folder-export/import flow exists.
- Password-protected public links, expiry enforcement, global use/download limits, and remote revocation are out of scope.
- The app must show a clear local-availability message instead of silently pretending a cloud-only file was shared.

## Existing code path reviewed

- `FilesViewModel.shareSelected()` selects files with `localPath`, emits a `ShareRequest`, and reports files that are not local.
- Android `shareLocalFiles()` uses `FileProvider` with `ACTION_SEND` / `ACTION_SEND_MULTIPLE`.
- `MainActivity` accepts incoming `ACTION_SEND` / `ACTION_SEND_MULTIPLE` URIs through `PendingShare`.

These are the existing app-to-app building blocks. They do not create an internet share URL.
