# Changelog

All notable changes to TeleStash are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Pre-release suffixes (`-alpha`, `-beta`, `-rc`) are published as GitHub
pre-releases and sort before the matching stable version.

## [Unreleased]

## [0.5.0] - 2026-12-16

### Changed

- Redesigned the app around a warm darkroom palette with Manrope typography,
  one ember accent, and a new stacked-photo logo, launcher icon, monochrome
  icon and notification glyph across gallery, albums, viewer, settings, auth
  and onboarding.
- Local cache upgrades now migrate from the previous schema instead of wiping
  the upload ledger, and duplicate scans filter in SQL.
- TDLib responses are type-checked at runtime instead of using an unchecked
  cast; backup, gallery and filter states are strongly typed end to end.
- Android backup extraction is explicitly disabled alongside `allowBackup`.

## [0.4.0] - 2026-12-12

### Added

- Debug builds (`-debug` APKs per ABI) are now attached to each release
  alongside the stable APKs. They keep readable class names for crash reports,
  install over a stable build, and are not debuggable.

### Changed

- Redesigned the app around a quiet archive aesthetic: ink-tinted neutrals, one
  deep-blue accent, monospaced archive dates and message IDs, a consistent
  three-destination navigation bar, and a flat logo with no gradients.
- Minimum Android version is now 14 (API 34); removed pre-Android 14
  permission and MediaStore compatibility code, plus migrations from
  pre-0.3.0 schemas.
- Internal cleanup: removed dead code and duplication across the sync,
  backup and UI layers.

## [0.3.0] - 2026-09-13

### Added

- Albums, built on Saved Messages topics: create, open, and move selected media
  into an album (forward + delete).
- Multi-select mode: long-press to start, select all, then bulk download or
  delete.
- Date-grouped gallery timeline with month headers.
- Perceptual-hash (aHash) duplicate skipping for uploads and auto-backup.
- Folder-scoped auto-backup with per-folder checkboxes in Settings.
- Login hint that surfaces `AuthenticationCodeTypeTelegramMessage`, so it is
  clear when the code arrives in the Telegram app instead of by SMS.

### Changed

- APK is now split per ABI with a universal fallback, cutting the download from
  ~95 MB to ~26 MB for most phones.

## [0.2.0] - 2026-09-12

### Added

- Multi-photo picker upload (`PickMultipleVisualMedia`).
- ExoPlayer video playback and a pinch-to-zoom photo viewer.
- WorkManager auto-backup with Wi-Fi and charging constraints.
- Room metadata cache, so the gallery renders instantly, with incremental
  history sync.
- DataStore-backed settings, plus onboarding for API credentials (no source
  edit needed).
- Keystore-wrapped TDLib database encryption.
- Correct Saved Messages resolution via `my_id` / `createPrivateChat`.

## [0.1.0] - 2026-09-12

### Added

- Phone authentication via TDLib/MTProto, including 2FA.
- Lossless photo upload, sent as documents to Saved Messages.
- Compose gallery grid with cached thumbnails, a viewer, delete, and download.
- Prebuilt TDLib AAR for all four ABIs.

<!-- Link reference definitions, newest first. -->
[Unreleased]: https://github.com/dacrab/telestash/compare/v0.5.0...HEAD
[0.5.0]: https://github.com/dacrab/telestash/compare/v0.4.0...v0.5.0
[0.4.0]: https://github.com/dacrab/telestash/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/dacrab/telestash/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/dacrab/telestash/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/dacrab/telestash/releases/tag/v0.1.0
