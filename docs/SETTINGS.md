# Settings plan

The owner asked for "a proper settings page" instead of one long scroll, and for a plan of what settings an app like Teragram should have (2026-12-15, D-047).

**Layout**
- Settings is a window with its categories listed on the left, each with an icon. One category shows at a time on the right, like macOS System Settings and Windows Settings.
- On a phone, the list fills the screen, and a category opens as its own page with a back arrow.
- Inside a page, settings sit in rounded groups. Each row has its name on the left (with a line of help under it when needed) and its control on the right: a switch, a button or a set of choices.

**Rules**
- Every row does something real today; planned ones stay in this file until they're built.
- No setting is hidden behind "Advanced".
- Defaults are chosen so that most people never open Settings.

Status: **Built** works now. **Planned** is proposed and not built; each needs the owner's yes before it's added.

## Account
| Setting | Status | Notes |
|---|---|---|
| Signed-in name and what lives where (Storage and Index channels) | Built | |
| Sign out (removes the session, cache and local index from this device) | Built | Asks first |
| Other signed-in devices (Telegram's active sessions, with Terminate) | Planned | Read from TDLib `getActiveSessions` |
| Second Telegram account | Planned | PRD lists multi-account as later |

## Appearance
| Setting | Status | Notes |
|---|---|---|
| Wallpaper (six pictures) | Built | |
| Theme: Dark / Light / Follow the system | Planned | The design system has light tokens; the owner hasn't decided whether the app stays dark only |
| Follow the system's Reduce motion | Built (automatic) | No switch needed; always on |
| Text size | Planned | Follows the system today |

## Playback
| Setting | Status | Notes |
|---|---|---|
| Play the next episode automatically | Built | |
| Posters from TMDB (your own key) | Built | Only titles and years are sent (D-043) |
| Preferred audio language | Planned | Picked from the file's tracks when it opens |
| Preferred subtitle language, or subtitles off | Planned | |
| Skip intro / Resume from where you stopped | Planned / Built | Resume is always on today |
| Hardware decoding | Planned | mpv's `hwdec`, for slow machines |

## Photos
| Setting | Status | Notes |
|---|---|---|
| Folders shown in Photos (switch per folder) | Built | D-044 |
| Show RAW files (NEF, CR2…) as plain tiles | Planned | Left out today because they can't be previewed |

## Storage on this device
| Setting | Status | Notes |
|---|---|---|
| Cache size (1–20 GB) and Clear cache now | Built | |
| Offline files: what's kept, Remove offline copies | Built | |
| Where downloads go | Built (Show folder) | A folder picker is planned |

## Transfers
| Setting | Status | Notes |
|---|---|---|
| Files moving at the same time (1–6) | Built | |
| Upload and download speed limits | Planned | |
| Only on Wi-Fi (Android) | Planned | |
| Keep going from the tray when the window closes | Built (automatic) | |

## Folder backup (desktop)
| Setting | Status | Notes |
|---|---|---|
| Folders backed up, with Pause, Resume and Stop | Built | |
| Remove files from the Drive when they're deleted here | Built | Per folder, off by default |

## Import and channels
| Setting | Status | Notes |
|---|---|---|
| Import Saved Messages | Built | Linked, not uploaded again |
| Import folders (pick channels, v1 ticked) | Built | D-041 |
| Encrypted v1 files (with the v1 password) | Built | |
| Rename "[TD]" channels to "[TG]" | Built | D-046 |
| Recycle Bin channel: what's in it, and Empty | Planned | D-042 makes the channel; emptying it is a separate, confirmed action |

## Vault
| Setting | Status | Notes |
|---|---|---|
| Lock after 1, 5, 15 or 60 minutes without use | Built | Always locks when Teragram closes |
| Lock all Vaults now | Built | |
| Change a Vault's password | Planned | Re-wraps the key; files aren't re-uploaded |

## Privacy and security
| Setting | Status | Notes |
|---|---|---|
| Lock Teragram with Touch ID / Windows Hello / the phone's lock | Planned | |
| Crash reports (opt-in, scrubbed) | Planned | RULES.md §3: off unless the user turns it on |
| Export logs | Built | Under About today |

## Updates
| Setting | Status | Notes |
|---|---|---|
| Check for updates automatically, Check now | Built | Only when the build has an update source |

## About
| Setting | Status | Notes |
|---|---|---|
| Version, Telegram's terms, Export logs | Built | |
| TMDB credit | Built | Under Playback, where the key is |
| Open-source licences | Planned | From THIRD_PARTY_NOTICES.md |
