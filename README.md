<div align="center">

<img src="assets/readme/logo.png" alt="NotifLedger" width="120">

# NotifLedger

**Your bank already told you what you spent. NotifLedger writes it down.**

NotifLedger turns the payment notifications already on your phone into a plain-text
[hledger](https://hledger.org) journal. No account, no server, no subscription, and nothing
typed in twice.

<a href="https://github.com/ukizet/NotifLedger/releases/latest"><img src="https://img.shields.io/github/v/release/ukizet/NotifLedger?label=release&style=flat-square&labelColor=0c0e12&color=34d399" alt="Release"></a>
<a href="https://github.com/ukizet/NotifLedger/releases"><img src="https://img.shields.io/github/downloads/ukizet/NotifLedger/total?label=downloads&style=flat-square&labelColor=0c0e12&color=34d399" alt="Downloads"></a>
<a href="https://github.com/ukizet/NotifLedger/actions/workflows/android.yml"><img src="https://img.shields.io/github/actions/workflow/status/ukizet/NotifLedger/android.yml?branch=master&label=ci&style=flat-square&labelColor=0c0e12&color=34d399" alt="CI"></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-34d399?style=flat-square&labelColor=0c0e12&logo=android&logoColor=white" alt="Android 8.0+">
<img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-34d399?style=flat-square&labelColor=0c0e12&logo=kotlin&logoColor=white" alt="Kotlin + Jetpack Compose">
<a href="LICENSE.txt"><img src="https://img.shields.io/badge/license-GPL--3.0-34d399?style=flat-square&labelColor=0c0e12" alt="GPL-3.0"></a>

<a href="https://github.com/ukizet/NotifLedger/releases/latest"><img src="https://img.shields.io/badge/Download-APK-34d399?style=for-the-badge&labelColor=0c0e12&logo=android&logoColor=white" alt="Download the Android APK" height="40"></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22org.notifledger.app%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fukizet%2FNotifLedger%22%2C%22author%22%3A%22ukizet%22%2C%22name%22%3A%22NotifLedger%22%7D"><img src="assets/readme/badge_obtainium.png" alt="Add to Obtainium" height="48"></a>

[Architecture](docs/architecture.md) · [Design rules](AGENTS.md) · [Releases](https://github.com/ukizet/NotifLedger/releases)

<table>
  <tr>
    <td><img src="./screenshots/Journal.jpg" width="200" alt="1"></td>
    <td><img src="./screenshots/Categorization.jpg" width="200" alt="2"></td>
    <td><img src="./screenshots/Raw.jpg" width="200" alt="3"></td>
    <td><img src="./screenshots/Donut.jpg" width="200" alt="4"></td>
    <td><img src="./screenshots/DonutSelected.jpg" width="200" alt="5"></td>
    <td><img src="./screenshots/Columns.jpg" width="200" alt="6"></td>
    <td><img src="./screenshots/Graph.jpg" width="200" alt="7"></td>
    <td><img src="./screenshots/Icons.jpg" width="200" alt="8"></td>
    <td><img src="./screenshots/Settings.jpg" width="200" alt="9"></td>
  </tr>
</table>

</div>

## Why NotifLedger

You have already read the notification: *Card purchase 42.50 EUR at Corner Market*. Opening an
expense app and typing that in afterwards is make-work — and the number you type is less
accurate than the one the bank sent you.

Most expense trackers want an account, a subscription or a sync service, and then keep your
transaction history somewhere you cannot `grep`. NotifLedger does none of that. It watches
notifications from the apps you choose, pulls out the amount, categorises it, and appends an
entry to an hledger journal file **you** picked — on your phone, in a folder you already back
up or sync.

The journal file is the only source of truth: plain text, append-only, diffable, git-friendly,
and readable by every other hledger tool. There is no database, no cache and no shadow copy of
your finances. The app declares no `INTERNET` permission, so it cannot send your data anywhere,
even by accident.

## Features

**Capture — notifications, not bank APIs**

- A [NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService)
  reads notifications from a **user-selected allowlist of packages**. Nothing is captured globally,
  and an empty allowlist captures nothing.
- Duplicate detection keyed on notification id, so the same payment is never posted twice.
- When the listener connects it also scans the notifications still in the shade, catching up on
  anything posted while the app was not running.
- Only what parsing needs is stored — title, text, package, timestamp. The raw notification is
  never logged or persisted.

**Parsing — one generic heuristic, no per-bank rules**

- Prefers the number a currency symbol or code sits next to (`€`, `$`, `£`, `USD`, `EUR`, …),
  skips card masks (`*1234`) and dates, then falls back to the first parseable number in the
  body, then the title.
- The notification title becomes the payee, so entries read like the notification did.
- Handles both decimal conventions — `184,50` as well as `184.50` — and grouped amounts
  (`1.234,56`, `1 234,56`).
  Whitespace-separated digit groups merge only when they read as thousands blocks, so
  `1234 184,50` is a reference number plus 184.50 — not 1234184.50.
- A notification with no number in it still posts a best-effort entry (title as payee, no amount)
  rather than being dropped.

**Categorisation — ordered regex rules, in YAML**

- Rules are an ordered list of `match` (regex) → `account`; the first match wins, case-insensitively.
- Anything unmatched falls back to `expenses:unknown`, so nothing is ever lost for lack of a rule.
- Edited in-app; the listener caches them at process start, so rule edits apply from the next
  app launch (not the next notification).

**The journal — hledger text, written straight through**

- Entries are written to a `content://` file you choose through the system file picker
  (Storage Access Framework), so the journal can live in a Syncthing/Dropbox folder, a git repo,
  or on the SD card.
- The money leg is filled in for you, so an entry is complete on arrival:

  ```
  2026-12-03 Corner Market
      expenses:groceries               42.50 EUR
      assets:bank:checking            -42.50 EUR
  ```

- Before every overwrite the previous content is copied to a timestamped
  `backups/journal_backup_<timestamp>.txt` inside the app, newest 10 kept. Those backups are
  full copies of financial data, so they are deliberately excluded from Android cloud backup and
  device transfer — and they are for reading by hand, never merged back automatically.

**Reviewing and fixing**

- The main list shows the whole journal, newest first, in **journal view** (one card per
  transaction, all postings) or **table view** (one row per transaction; tap a column header to
  sort by date, payee, account, amount or currency, either direction).
- Pagination with a page-size setting, so a years-old journal still opens instantly.
- Named filters as tri-state chips — **included**, **excluded** or **off** — persisted to YAML.
- Swipe a transaction to delete it, tap to edit it; bulk-edit a selection's payee, account,
  currency or date. Amounts are deliberately not bulk-editable.
- **Quick add** for the payment the notification missed: amount, payee, account (pre-filled from
  your default payment account, overridable), currency and date defaulting to now, plus optional
  note and split postings with a balance check.
- **Raw journal** is read-only on purpose: edits go through the list, so raw hledger text is
  never silently mangled.

**Insights**

- Spending by category as a donut, spending over time as bars, and a transaction count, all over
  a period you choose (default 7 days) and filtered to the accounts you care about.
- Currency is taken from the period's dominant currency rather than guessed globally.

**Diagnostics**

- An in-app log with info/warning/error filters and a raw log view, plus the persistent
  "NotifLedger is listening" notification that keeps the listener alive.
- A **Test** tab: paste a notification title and text, run the real parser and write the entry —
  no bank push required, handy before you trust it with money.

## Quick start

You need Android 8.0 (API 26) or newer. Grab `app-release.apk` from the
[latest release](https://github.com/ukizet/NotifLedger/releases/latest) and install it (Android
will ask you to allow installing apps from this source).

Prefer to have updates handled for you? **Add to Obtainium** above hands this repo to
[Obtainium](https://github.com/ImranR98/Obtainium), which watches the releases here and updates the
installed app in place.

Open the app and follow the setup checklist:

1. **Pick journal file** — choose or create the `.journal` file to write to. It does not have to
   exist yet.
2. **Grant notification access** — opens the system screen. It is a protected permission; nothing
   in the app can grant it silently.
3. **Add a notification source** — tick the banking or payment apps you want captured. Start with
   one and check the entries it produces.
4. **Set default account** — the account the money moves through, e.g. `assets:bank:checking`.

The checklist disappears once everything is done. From then on, a payment notification shows up
as a journal entry within a second or two.

> [!NOTE]
> Categorisation rules, filters and logs live in the app's private storage; only the journal itself
> is a file you own. That is the one thing worth backing up, and it is already plain text.

## How it works

```mermaid
flowchart LR
    A[Bank app<br/>posts a notification] --> B[NotifListener<br/>allowlist + dedup]
    B --> C[NotificationHandler<br/>categorisation rules]
    C --> D[ParserEngine<br/>find the amount]
    D --> E[JournalRepository<br/>backup, then write]
    E --> F[(hledger journal<br/>content:// file)]
```

`onNotificationPosted` only enqueues; a single IO worker does dedup, parsing and the write, so the
main looper never blocks. Every read-modify-write of the journal goes through one
`JournalRepository` with its own mutex, and the text formatting itself (`JournalWriter`) is pure —
it never touches a file. [docs/architecture.md](docs/architecture.md) has the full picture.

## What it deliberately isn't

These are design decisions, not a backlog:

- **No bank APIs or Open Banking.** Notifications only, to keep credentials and OAuth surface out
  of the app entirely.
- **No cloud backend, no accounts, no sync service.** Sync is whatever you already use for the
  journal file.
- **No auto-categorisation by machine learning.** Rules stay legible and debuggable.
- **No per-bank parser configuration.** The generic heuristic above is enough.
- **No database or cache layer.** The journal file and DataStore preferences are it.
- **No DI framework.** Dependencies are constructed by hand in `NotifLedgerApp`.

Low-confidence parsing still beats a confirmation gate: easy-to-find, easy-to-fix mistakes are
cheaper than reviewing every entry.

## Building from source

The dev environment is managed by [devenv](https://devenv.sh) (Nix) and brings the Android SDK,
JDK 17 and Gradle with it:

```bash
devenv shell
build     # ./gradlew assembleDebug
install   # ./gradlew installDebug
```

Run the JVM unit tests (including the Robolectric ones) from inside the same shell:

```bash
devenv shell -- ./gradlew testDebugUnitTest
devenv shell -- ./gradlew assembleDebugAndroidTest   # compiles the instrumented tests
```

The instrumented tests need a connected device or emulator:
`./gradlew connectedDebugAndroidTest`.

> [!IMPORTANT]
> Run every build, test and device command through `devenv shell`. The shell sets `GRADLE_USER_HOME`
> and points AGP at the SDK's `aapt2`; a bare `./gradlew` outside it will fail on NixOS. Nothing is
> hand-configured outside `devenv.nix`.

CI ([android.yml](.github/workflows/android.yml)) runs `assembleDebug`, `testDebugUnitTest` and
`assembleDebugAndroidTest` on pushes and PRs to `develop` and `master`, and builds a signed release
APK from a `v*` tag.

## Project layout

```
app/src/main/java/org/notifledger/app/
├── notification/   NotifListener, handler, dedup, status notification
├── parser/         ParserEngine (generic heuristic), RuleIO (YAML rules)
├── journal/        JournalRepository (SAF I/O), JournalWriter (pure text), backups
├── filters/        Saved filter categories
├── stats/          Statistics calculations
├── settings/       Settings codecs
└── ui/             Compose screens, per-screen ViewModels, shared components
```

Tests mirror those packages under `app/src/test`; fakes live in `app/src/sharedTest` and are wired
into both the JVM and instrumented source sets. There is deliberately no mocking framework.

## Docs

- [docs/architecture.md](docs/architecture.md) — diagrams of the capture, write and UI flows.
- [AGENTS.md](AGENTS.md) — build commands, design invariants, coding standards and the non-goals
  above, written for whoever (or whatever) works on the code next.

## License

[GPL-3.0](LICENSE.txt). Use it, fork it, ship it — just keep the source open, so the next person
can check what it does with their notifications.
