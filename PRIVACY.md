# Privacy

**Teragram 1.0 (beta) · last updated 1 December 2026.** This is the plain-language privacy notice that ships with the app.

## The short version
Teragram has no servers. Your files go from your device to your own Telegram account and back. We, the people who make Teragram, never receive your files, their names, your phone number or anything about how you use the app.

## Who Teragram talks to
| Service | When | What it sends |
|---|---|---|
| **Telegram** | Always, while you're signed in | Everything Teragram stores goes to your own Telegram account, through Telegram's official library (TDLib): your files, the Drive's index of folders and names, and playback positions. Telegram's [Terms](https://telegram.org/tos) and [privacy policy](https://telegram.org/privacy) apply. |
| **GitHub** | At most once a day, only if this build has an update source and "Check for updates" is on (Settings › Updates) | A plain request for the latest release page, from your IP address, with the generic name "Teragram-update-check". Nothing about you or your files. Teragram never downloads or installs an update by itself. |

Nothing else. There are no analytics, ads, trackers, accounts or crash-report uploads.

## What's stored where
- **In your Telegram account:**
  - Two private channels, "Teragram Storage" (your files) and "Teragram Index" (folders, names, stars, playback positions).
  - Any chats you chose to import from (Saved Messages, Teragram v1). Imported files are linked, not copied, and the originals are never changed.
- **On each device:**
  - A copy of the Drive's index, thumbnails, and Telegram's cache of recently played files, within the limit you set.
  - Files you choose to keep offline.
  - Your settings and a small log.
  - The Telegram session is encrypted with a key kept in the system keychain (macOS Keychain, Windows DPAPI, Android Keystore).
  - The app's folder is readable only by your user account.
- **Signing out** deletes that account's data from the device and ends the Telegram session.

## Vaults
- **What's encrypted:** files and file names in a Vault folder are encrypted on your device before upload. Telegram, and anyone with access to your account, sees only that a Vault exists, how big its files are, and when they changed.
- **How it opens:** only your passphrase or your recovery key can open a Vault.
  - If you lose both, no one can open it: not you, not Telegram, not us.
  - Keys are kept only in memory while a Vault is unlocked, and it locks itself after a period without use.
- **Decrypted copies:** opening a Vault file in another app, or downloading it, saves a decrypted copy to your Downloads folder. The app tells you when it does.
- **Status:** the Vault format is new and hasn't had an external cryptography review yet (docs/VAULT_FORMAT.md).

## Folder backup (desktop)
- When you choose a folder to back up, Teragram reads the files in it and uploads them into Drive › Backups in your Telegram account.
- Files you delete from the folder are moved to the Drive's Trash, never deleted for good.

## Logs and crashes
- Teragram keeps a small log on your device, to help with bug reports. It records events such as "upload done" or "drive ready", with numbers and random ids. It never records file names, folder names, phone numbers, login codes, passphrases or keys.
- Crashes are written to the same log.
- Nothing is sent anywhere. Settings › About › Export logs saves a copy to your Downloads folder, so you can choose to attach it to a bug report.

## Teragram v1 encrypted files
If you decrypt your Teragram v1 files (Settings › Import), your v1 passphrase is used on your device only, and only for that run. It isn't saved. Decrypted copies are uploaded to your Drive as normal files; the v1 originals stay as they are.

## Your control
Everything Teragram stores is in your Telegram account or on your device, and you can delete it at any time:
- files and folders, from the Drive;
- everything, by deleting the two channels in Telegram;
- a device's data, by signing out.

## Changes
If this notice changes, the new version ships with the app update and is listed in CHANGELOG.md.
