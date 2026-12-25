# NotifLedger codebase wiki

This wiki is the file-level guide to NotifLedger: what each file is for, how
the packages fit together, and where state and runtime flows live.

- [Source map](source-map.md) — every production file, resource, and repo-level
  config, with its job.
- [Data, state, and flows](data-and-flows.md) — what is persisted where, the
  notification and manual-entry paths, editing, undo, and navigation.
- [Build and test map](tests.md) — source sets, test layers, every test file,
  commands, and CI.

For diagrams of the main flows, see [architecture.md](../architecture.md). For
the rules of the project — build commands, design invariants, coding standards,
and explicit non-goals — see [AGENTS.md](../../AGENTS.md). This wiki describes
the current code; if it ever disagrees with the source, the source wins.

## What the app is

NotifLedger is a single-module Android app (Kotlin + Jetpack Compose) that turns
bank and payment notifications into [hledger](https://hledger.org) journal
entries. A `NotificationListenerService` watches a user-selected allowlist of
apps, extracts an amount with a generic heuristic, categorizes it with ordered
regex rules, and appends a transaction to a user-chosen journal file through
Android's Storage Access Framework. A manual quick-add path writes the same
transaction type to the same file.

Deliberate constraints shape the code:

- No DI framework. `NotifLedgerApp` constructs the shared objects by hand.
- No database or cache layer. The journal file is the transaction source of
  truth; settings live in DataStore; rules, filters, logs, and backups are plain
  files under the app's internal `filesDir`.
- The journal file is plain, diffable text. Normal capture appends; edits and
  deletes are explicit rewrites. `JournalWriter` is pure text handling;
  `JournalRepository` owns all journal I/O.
- The parser is one generic heuristic, not a bank-specific configuration.
- Low-confidence parses still produce a best-effort entry instead of a
  confirmation gate.

## Repository at a glance

```text
NotifLedger/
├── app/                         the only Gradle module
│   ├── build.gradle.kts         Android config, dependencies, test wiring
│   └── src/
│       ├── main/                production Kotlin, manifest, resources
│       ├── test/                JVM and Robolectric tests
│       ├── androidTest/         instrumented tests
│       └── sharedTest/          fakes wired into test + androidTest
├── docs/                        architecture diagrams, this wiki, samples
├── assets/readme/               README logo and badge images
├── fastlane/metadata/           F-Droid store listing text
├── fdroiddata/metadata/         F-Droid build metadata
├── screenshots/                 app screenshots
├── notifledger-screenshots/     local screenshot output (gitignored)
├── demo.journal                 fictional demo journal for screenshots/manual use
├── devenv.nix / devenv.yaml     Nix dev environment and its inputs
├── build.gradle.kts             root plugin versions
├── settings.gradle.kts          repositories and `:app` include
├── gradle.properties            Gradle/AndroidX/Kotlin settings
├── gradlew / gradlew.bat        Gradle wrapper
├── .github/workflows/android.yml  CI build, test, and tagged release
├── README.md                    user-facing project overview
├── AGENTS.md                    contributor rules and design source of truth
└── LICENSE.txt                  GPL-3.0
```

Generated/local directories (`.gradle/`, `.gradle-user-home/`, `build/`,
`.kotlin/`, `.devenv/`, `.android/`, `local.properties`) are gitignored. Do not
hand-edit `local.properties`; the dev shell generates it.

## Production package map

Everything under `app/src/main/java/org/notifledger/app/`:

```text
org.notifledger.app
├── MainActivity.kt          launcher activity; theme, permission, NavHost
├── NotifLedgerApp.kt        Application: manual wiring and process-wide state
├── SettingsManager.kt       DataStore flows/setters (declared in package
│                            `org.notifledger.app.settings`, despite its path)
├── model/                   immutable transaction/filter/sort data types
├── parser/                  generic amount parser and rule YAML I/O
├── notification/            listener service, dedup, categorization, status notification
├── journal/                 journal I/O, pure text writer, session, undo history, backups
├── filters/                 saved filter YAML I/O and account matching
├── stats/                   spending aggregations and period ranges
├── log/                     in-memory + file logger
├── settings/                DataStore value codecs
└── ui/                      Compose screens, ViewModels, shared components, theme
```

Rough dependency direction:

- `model` and `log` are leaves.
- `parser`, `journal`, `filters`, `stats`, and `settings` depend on `model`
  and/or `log`; `settings` also references `JournalHistory` for its default undo
  size.
- `notification` depends on `parser`, `model`, `journal`, and `log`; it reaches
  app-wide settings and repositories through `NotifLedgerApp`.
- `ui` depends on all of the above and on `NotifLedgerApp` for shared objects.
- `NotifLedgerApp` is the composition root: settings, repository, session,
  history, logger, rule cache, and the IO write scope.

## Where to look first

| If you want to change… | Start with |
| --- | --- |
| how notification text becomes an amount | [ParserEngine.kt](../../app/src/main/java/org/notifledger/app/parser/ParserEngine.kt), [NotificationHandler.kt](../../app/src/main/java/org/notifledger/app/notification/NotificationHandler.kt), and their tests |
| which apps are captured and how duplicates are dropped | [NotifListener.kt](../../app/src/main/java/org/notifledger/app/notification/NotifListener.kt), [NotificationDedup.kt](../../app/src/main/java/org/notifledger/app/notification/NotificationDedup.kt), [NotificationSourcesScreen.kt](../../app/src/main/java/org/notifledger/app/ui/NotificationSourcesScreen.kt) |
| the journal text format or edit behavior | [JournalWriter.kt](../../app/src/main/java/org/notifledger/app/journal/JournalWriter.kt), [JournalRepository.kt](../../app/src/main/java/org/notifledger/app/journal/JournalRepository.kt), [JournalSession.kt](../../app/src/main/java/org/notifledger/app/journal/JournalSession.kt) |
| the main transaction list, filters, sort, paging, or table | [MainViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/MainViewModel.kt), [MainScreen.kt](../../app/src/main/java/org/notifledger/app/ui/MainScreen.kt), [MainTransactionSection.kt](../../app/src/main/java/org/notifledger/app/ui/MainTransactionSection.kt), [EntryList.kt](../../app/src/main/java/org/notifledger/app/ui/EntryList.kt), [EntrySorting.kt](../../app/src/main/java/org/notifledger/app/ui/EntrySorting.kt) |
| the quick-add form | [QuickAddScreen.kt](../../app/src/main/java/org/notifledger/app/ui/QuickAddScreen.kt), [QuickAddViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/QuickAddViewModel.kt), [TransactionForm.kt](../../app/src/main/java/org/notifledger/app/ui/components/TransactionForm.kt) |
| categorization rules | [CategorizationRulesScreen.kt](../../app/src/main/java/org/notifledger/app/ui/CategorizationRulesScreen.kt), [CategorizationRulesViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/CategorizationRulesViewModel.kt), [RuleIO.kt](../../app/src/main/java/org/notifledger/app/parser/RuleIO.kt) |
| settings keys or defaults | [SettingsManager.kt](../../app/src/main/java/org/notifledger/app/SettingsManager.kt), [SettingsCodecs.kt](../../app/src/main/java/org/notifledger/app/settings/SettingsCodecs.kt), [SettingsScreen.kt](../../app/src/main/java/org/notifledger/app/ui/SettingsScreen.kt) |
| statistics or charts | [Statistics.kt](../../app/src/main/java/org/notifledger/app/stats/Statistics.kt), [StatsPeriod.kt](../../app/src/main/java/org/notifledger/app/stats/StatsPeriod.kt), [StatisticsScreen.kt](../../app/src/main/java/org/notifledger/app/ui/StatisticsScreen.kt) |
| category icons | [CategoryIcons.kt](../../app/src/main/java/org/notifledger/app/ui/CategoryIcons.kt), [CategoryIconsViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/CategoryIconsViewModel.kt), [CategoryIconsScreen.kt](../../app/src/main/java/org/notifledger/app/ui/CategoryIconsScreen.kt) |
| app wiring, startup, or process-wide state | [NotifLedgerApp.kt](../../app/src/main/java/org/notifledger/app/NotifLedgerApp.kt), [MainActivity.kt](../../app/src/main/java/org/notifledger/app/MainActivity.kt) |
| build or test setup | [tests.md](tests.md), [app/build.gradle.kts](../../app/build.gradle.kts), [devenv.nix](../../devenv.nix) |

## The short version of the runtime

1. `MainActivity` starts the Compose app and requests notification permission on
   Android 13+. `NotifLedgerApp.onCreate` initializes logging, settings, the
   process-lifetime rule cache, the status notification, and the category-icon
   registry.
2. The **notification path** enters `NotifListener.onNotificationPosted`, which
   only enqueues. One IO worker checks the package allowlist, checks the journal
   URI, updates the persisted dedup state, parses and categorizes the
   notification, then calls `JournalRepository.appendRaw`. A parse with no
   amount still writes a best-effort entry.
3. The **manual path** starts at `QuickAddScreen` / `TransactionForm`, writes
   through `QuickAddViewModel` and `JournalRepository.append`, and updates the
   shared `JournalSession` with the parsed entries.
4. Every journal mutation goes through `JournalRepository`: a mutex serializes
   read-modify-write, work runs on `Dispatchers.IO`, the previous content is
   backed up, and successful writes are recorded in `JournalHistory` for
   in-memory undo/redo.
5. `JournalSession` holds the parsed journal entries for the process lifetime.
   The Main screen combines those entries with sort, filters, page size, and
   page number through `EntryList.visible`, and reloads from the file when the
   activity resumes.

## Wiki conventions

- All paths in this wiki are relative to the repository root unless stated
  otherwise.
- "Production" means `app/src/main`; tests and fakes live in the other three
  source sets and are mapped in [tests.md](tests.md).
- This is a documentation snapshot. Add or rename a production file and this
  wiki should be updated in the same change.
