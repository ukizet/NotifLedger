# Source map: which file does what

This page is the file-by-file reference for the production code and the
repository-level configuration. Tests and fakes are mapped separately in
[tests.md](tests.md). Paths are relative to the repository root.

## Entry points and app wiring

| File | Job |
| --- | --- |
| [MainActivity.kt](../../app/src/main/java/org/notifledger/app/MainActivity.kt) | Launcher `ComponentActivity`. Enables edge-to-edge, collects the colour-source and black-background settings, wraps the UI in `NotifLedgerTheme`, requests `POST_NOTIFICATIONS` on Android 13+, and hosts `NotifLedgerNavGraph`. |
| [NotifLedgerApp.kt](../../app/src/main/java/org/notifledger/app/NotifLedgerApp.kt) | `Application` and composition root. Creates `SettingsManager`, `JournalHistory`, `JournalRepository`, `JournalSession`, and the IO `writeScope`; initializes `AppLogger`, loads the cached categorization rules, posts the listener status notification, and warms the Lucide icon registry. Exposes suspend getters used by the notification path (`getJournalUri`, `getDefaultAccount`, `getDefaultCurrency`, `getAllowedNotificationPackages`, `getProcessedNotificationIds`, `getCategorizationRules`). |
| [SettingsManager.kt](../../app/src/main/java/org/notifledger/app/SettingsManager.kt) | DataStore access for all settings: typed `Flow` getters, suspend setters, defaults, and the `Context.dataStore` extension (DataStore name `"settings"`). The file sits at the app package root but declares `package org.notifledger.app.settings`. |
| [AndroidManifest.xml](../../app/src/main/AndroidManifest.xml) | Declares `NotifLedgerApp`, the launcher `MainActivity`, the `NotifListener` service with `BIND_NOTIFICATION_LISTENER_SERVICE`, notification permission, backup rules, and a launcher-intent `<queries>` block used by the app picker. |

## Data model (`model/`)

| File | Job |
| --- | --- |
| [Transaction.kt](../../app/src/main/java/org/notifledger/app/model/Transaction.kt) | The value written to the journal: `Transaction(date, payee, postings, note, source)`, `Posting(account, amount, currency)`, and `Source { Notification, Manual }`. `source` is not persisted in the journal. |
| [CategorizationRule.kt](../../app/src/main/java/org/notifledger/app/model/CategorizationRule.kt) | One ordered rule: `match` regex plus target `account`. |
| [TransactionFilter.kt](../../app/src/main/java/org/notifledger/app/model/TransactionFilter.kt) | Saved filter category: `label`, `account`, and `FilterMode { INCLUDE, EXCLUDE, OFF }`. |
| [SortOrder.kt](../../app/src/main/java/org/notifledger/app/model/SortOrder.kt) | Sort vocabulary: `SortDirection`, `SortColumn` (date, payee, account, amount, currency; amount is flagged for alignment), and the ten `SortOrder` values with their stored-string conversions. |
| [DisplayMode.kt](../../app/src/main/java/org/notifledger/app/model/DisplayMode.kt) | `Journal` (card list) or `Table` view, with stored-string conversions and a journal fallback. |
| [ColorSource.kt](../../app/src/main/java/org/notifledger/app/model/ColorSource.kt) | Theme colour source: `Dynamic` (Material You) or `BuiltIn`, with stored-string conversions. |

## Parsing (`parser/`)

| File | Job |
| --- | --- |
| [ParserEngine.kt](../../app/src/main/java/org/notifledger/app/parser/ParserEngine.kt) | Pure generic amount extraction. Finds number runs, skips dates and card masks, prefers a number adjacent to a currency marker, falls back to the first parseable number, then tries the title; handles Norwegian commas and grouped thousands; builds a two-posting notification `Transaction` with the second leg left blank for auto-balancing. Returns `null` when no amount exists. |
| [RuleIO.kt](../../app/src/main/java/org/notifledger/app/parser/RuleIO.kt) | SnakeYAML load/save of `filesDir/rules/categorization.yaml`. Skips entries without an `account`, logs and returns an empty list on malformed YAML, and omits a blank `match` when writing. |

## Notification capture (`notification/`)

| File | Job |
| --- | --- |
| [NotifListener.kt](../../app/src/main/java/org/notifledger/app/notification/NotifListener.kt) | `NotificationListenerService`. `onNotificationPosted` only enqueues into an unbounded `Channel`; one IO worker consumes notifications. The worker checks the allowlist, requires a journal URI, applies dedup, reads `android.title` / `android.text`, loads current settings/rules, builds a transaction, and calls `JournalRepository.appendRaw`. Dedup state is persisted only after a successful write. `onListenerConnected` re-posts the status notification and replays still-active notifications sorted by post time. `onListenerDisconnected` hides the status notification. |
| [NotificationHandler.kt](../../app/src/main/java/org/notifledger/app/notification/NotificationHandler.kt) | Notification policy and transaction construction: allowlist check, ordered regex categorization (first match wins, case-insensitive, malformed regex skipped, fallback `expenses:unknown`), `parseTransaction`, `createBestEffortTransaction` (two empty-amount postings), and `processNotification` (parse, else best effort). |
| [NotificationDedup.kt](../../app/src/main/java/org/notifledger/app/notification/NotificationDedup.kt) | Dedup state as newline-separated IDs made from `postTime` and `key` joined by a pipe. `add` returns `null` for an already-seen ID and otherwise returns the updated state capped at the newest 200 entries. |
| [NotificationHelper.kt](../../app/src/main/java/org/notifledger/app/notification/NotificationHelper.kt) | Builds the persistent “NotifLedger is listening” notification (channel, ID 9001, tap opens `MainActivity`), checks whether the listener component is enabled in `Settings.Secure`, and shows/hides the notification. |

## Journal storage (`journal/`)

| File | Job |
| --- | --- |
| [JournalWriter.kt](../../app/src/main/java/org/notifledger/app/journal/JournalWriter.kt) | Pure text layer; no file I/O. `format` writes a transaction (auto-balancing one blank posting, filling multiple blanks with zero, normalizing commas), `readAll` parses entries with `lineOffset`, and `appendToContent*`, `replaceInContent`, `replaceManyInContent`, and `deleteFromContent` return updated content plus reparsed entries. Also defines `JournalEntry`, `JournalWriteResult`, and `normalizeAmount`. |
| [JournalRepository.kt](../../app/src/main/java/org/notifledger/app/journal/JournalRepository.kt) | The only journal I/O point. A `Mutex` serializes public operations; work runs on `Dispatchers.IO`. Supports `read`, `append`, `appendRaw`, `replace`, `replaceMany`, `delete`, and `restore` through `ContentResolver`. Every overwrite first writes a timestamped backup (aborting the write if the backup fails), prunes to the newest 10, and successful mutations are recorded in `JournalHistory` (except `restore`). |
| [JournalSession.kt](../../app/src/main/java/org/notifledger/app/journal/JournalSession.kt) | Process-lifetime in-memory view of the parsed journal: `entries` and `isLoading` StateFlows. `refresh()` reads the current path through the repository and parses off the main thread; `apply()` installs entries returned by a write. |
| [JournalHistory.kt](../../app/src/main/java/org/notifledger/app/journal/JournalHistory.kt) | In-memory undo/redo stack of complete before/after journal strings. Records writes, discards the redo branch on a new write, enforces the configured step limit, and returns `JournalUndoStep(expected, restore)` for a guarded restore. Exposes `canUndo` / `canRedo`. |
| [JournalBackup.kt](../../app/src/main/java/org/notifledger/app/journal/JournalBackup.kt) | Backup filename helper (`journal_backup_yyyyMMdd_HHmmss_SSS.txt`) and the pruning rule that only matches generated backup names and keeps the newest N. |

## Filters and statistics

| File | Job |
| --- | --- |
| [filters/FilterIO.kt](../../app/src/main/java/org/notifledger/app/filters/FilterIO.kt) | SnakeYAML load/save of `filesDir/filters/filters.yaml`. Reads `label`, `account`, and `mode`; supports legacy `active` booleans. When `mode` is missing or unknown, legacy `active=false` means `OFF`, otherwise `INCLUDE`. Malformed YAML logs and returns an empty list. |
| [filters/FilterMatcher.kt](../../app/src/main/java/org/notifledger/app/filters/FilterMatcher.kt) | Builds include/exclude account sets and tests an entry: an include set requires any posting to match; an exclude set rejects any posting match. Account matching is exact or a `parent:` sub-account prefix. |
| [stats/Statistics.kt](../../app/src/main/java/org/notifledger/app/stats/Statistics.kt) | Pure spending math over `JournalEntry`: transaction count, dominant currency, totals by top-level expense category, and totals per period. Filters by date window and selected accounts, counts only expense legs, and buckets by day (≤31 days), week labeled by its Monday (≤180), or month. |
| [stats/StatsPeriod.kt](../../app/src/main/java/org/notifledger/app/stats/StatsPeriod.kt) | Period value types and range helpers: `DateRange`, `PeriodPreset` (7 days, 30 days, this year, last year), `monthRange`, and `recentMonths`. |

## Logging and settings codecs

| File | Job |
| --- | --- |
| [log/AppLogger.kt](../../app/src/main/java/org/notifledger/app/log/AppLogger.kt) | Thread-safe app logger with an in-memory ring of 500 entries, subscriber callbacks, and an optional file sink (`filesDir/logs/notifledger.log`). Rotates the file to `.1` at startup if it exceeds 1 MB; `clear()` empties memory and truncates the file. |
| [settings/SettingsCodecs.kt](../../app/src/main/java/org/notifledger/app/settings/SettingsCodecs.kt) | Pure codecs for DataStore values: comma-separated notification sources, sorted newline/tab category-icon maps, and normalization of the filter-row limit (minimum 1) and undo-buffer size (1–50). |

## UI: navigation, host, and theme

| File | Job |
| --- | --- |
| [ui/Screen.kt](../../app/src/main/java/org/notifledger/app/ui/Screen.kt) | Sealed navigation destinations and their route strings: `main`, `quick_add`, `raw_journal`, `categorization_rules`, `notification_sources`, `logs`, `statistics`, `settings`, `category_icons`. |
| [ui/NotifLedgerNavGraph.kt](../../app/src/main/java/org/notifledger/app/ui/NotifLedgerNavGraph.kt) | `NavHost` with slide/fade transitions and one destination wrapper per screen. Creates each screen's ViewModel; the Statistics destination also resolves the Main back-stack entry's `MainViewModel` so a chart tap can add a filter and pop back. |
| [ui/Theme.kt](../../app/src/main/java/org/notifledger/app/ui/Theme.kt) | Material 3 theme: built-in light/dark schemes, AMOLED pure-black surfaces, optional Material You dynamic colours, and the `NotifLedgerTheme` entry point. |

## UI: Main screen cluster

| File | Job |
| --- | --- |
| [ui/MainScreen.kt](../../app/src/main/java/org/notifledger/app/ui/MainScreen.kt) | Main scaffold and composition: onboarding checklist, no-journal / empty-journal states, snackbar effect, reload on `ON_RESUME`, journal file picker (persists read/write URI permission), FAB, bottom bar, and the selection/edit-dialog state passed to the section and dialogs. |
| [ui/MainTransactionSection.kt](../../app/src/main/java/org/notifledger/app/ui/MainTransactionSection.kt) | The content below the scaffold: sort control, undo/redo buttons, filter row, selection bar, journal-list or table pane, and the pagination footer with page-size menu and previous/next stepper. |
| [ui/MainDialogs.kt](../../app/src/main/java/org/notifledger/app/ui/MainDialogs.kt) | Hosts the edit-transaction dialog (reuses `TransactionForm`) and the bulk-change dialog, wiring their callbacks to `MainViewModel`. |
| [ui/MainSortControl.kt](../../app/src/main/java/org/notifledger/app/ui/MainSortControl.kt) | Dropdown chip listing every `SortOrder` with a localized label. |
| [ui/MainPageSizeMenu.kt](../../app/src/main/java/org/notifledger/app/ui/MainPageSizeMenu.kt) | Page-size dropdown with presets 10/20/50/100 and a custom positive-number dialog. |
| [ui/MainViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/MainViewModel.kt) | Main screen state and actions. Collects settings (sort, display mode, page limit, filter-row limit, undo limit, journal path), loads and persists filters, derives `entryPage` by combining session entries with sort/filters/page, exposes suggestions and category icons, reloads the session, and implements edit, delete, bulk change, undo/redo, paging, and filter CRUD. Resets the page when sort/page size/filters change. |
| [ui/EntryList.kt](../../app/src/main/java/org/notifledger/app/ui/EntryList.kt) | Pure filter → sort → paginate pipeline returning `EntryPage`. Also exports `toggleSelection` and `formatDisplayDate`. |
| [ui/EntrySorting.kt](../../app/src/main/java/org/notifledger/app/ui/EntrySorting.kt) | Sort comparators, table-header toggle behavior, sort-indicator lookup, and first-posting accessors used by the table and list. Text sorts are case-insensitive with newest-date tie-breaking. |
| [ui/Suggestions.kt](../../app/src/main/java/org/notifledger/app/ui/Suggestions.kt) | Extension helpers that derive sorted distinct payee and account suggestions from journal entries. |

## UI: other screens and their ViewModels

| File | Job |
| --- | --- |
| [ui/QuickAddScreen.kt](../../app/src/main/java/org/notifledger/app/ui/QuickAddScreen.kt) | Quick-add scaffold. Builds an initial manual `Transaction` for today with `expenses:unknown` and the default currency, then hands it to `TransactionForm` with the default payment account; saving triggers the ViewModel and returns to the previous screen. |
| [ui/QuickAddViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/QuickAddViewModel.kt) | Supplies default account/currency and journal-derived suggestions; appends the transaction through `writeScope` and `JournalRepository`, updates `JournalSession`, and publishes a snackbar message. |
| [ui/RawJournalScreen.kt](../../app/src/main/java/org/notifledger/app/ui/RawJournalScreen.kt) | Read-only monospace view of the raw journal with loading, empty, error, and loaded states. |
| [ui/RawJournalViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/RawJournalViewModel.kt) | Exposes the configured journal path and a suspend raw read through `JournalRepository`. |
| [ui/CategorizationRulesScreen.kt](../../app/src/main/java/org/notifledger/app/ui/CategorizationRulesScreen.kt) | Ordered rule list with add/edit/delete dialogs, regex validation, account suggestions, and save through the ViewModel. |
| [ui/CategorizationRulesViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/CategorizationRulesViewModel.kt) | Loads and saves `rules/categorization.yaml` via `RuleIO`, keeps the displayed rule list, exposes account suggestions from the session, and provides the latest cached list for edit/delete operations. |
| [ui/NotificationSourcesScreen.kt](../../app/src/main/java/org/notifledger/app/ui/NotificationSourcesScreen.kt) | Allowlisted package list with resolved app labels, remove action, and a searchable picker of installed launcher apps. |
| [ui/NotificationSourcesViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/NotificationSourcesViewModel.kt) | Exposes the allowlist flow and writes changes to DataStore. |
| [ui/SettingsScreen.kt](../../app/src/main/java/org/notifledger/app/ui/SettingsScreen.kt) | Settings UI: listener status with a link to system notification-listener settings, journal file picker, display mode, dynamic colour (API 31+), black-background toggle, links to sources/logs, test-notification dialog, default account/currency, filter-row limit, and undo-buffer size. |
| [ui/SettingsViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/SettingsViewModel.kt) | Exposes settings flows and setters; implements `simulateNotification` by parsing with `ParserEngine` directly (hardcoded `expenses:unknown`, bypassing categorization rules) and appending to the journal. |
| [ui/StatisticsScreen.kt](../../app/src/main/java/org/notifledger/app/ui/StatisticsScreen.kt) | Statistics UI: multi-select accounts, period presets / recent months / custom date range, dominant-currency selection, transaction count, category donut, spending bars, and spending line chart. Tapping a donut slice or legend row invokes `onCategoryClick`. |
| [ui/StatisticsViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/StatisticsViewModel.kt) | Exposes session entries and account suggestions to the statistics screen. |
| [ui/LogsScreen.kt](../../app/src/main/java/org/notifledger/app/ui/LogsScreen.kt) | Log viewer with structured entries / raw-file modes, level filters, summary counts, clear confirmation, and auto-scroll when already near the bottom. |
| [ui/LogsViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/LogsViewModel.kt) | Subscribes to `AppLogger` and exposes its snapshot as a StateFlow; unsubscribes when cleared. |
| [ui/CategoryIconsScreen.kt](../../app/src/main/java/org/notifledger/app/ui/CategoryIconsScreen.kt) | Tracked category list; add-category dialog, icon picker dialog, and remove action. |
| [ui/CategoryIconsViewModel.kt](../../app/src/main/java/org/notifledger/app/ui/CategoryIconsViewModel.kt) | Tracks categories in DataStore, derives available categories from journal accounts plus rule accounts, and supports add/remove/set-icon. A category can be tracked with no icon yet. |
| [ui/CategoryIcons.kt](../../app/src/main/java/org/notifledger/app/ui/CategoryIcons.kt) | Pure icon resolution: use the first posting's account, walk parent accounts until an icon is found, and resolve an unknown or missing ID to the default `shapes`. |

## UI: shared components (`ui/components/`)

| File | Job |
| --- | --- |
| [AccountField.kt](../../app/src/main/java/org/notifledger/app/ui/components/AccountField.kt) | Editable account text field with filtered dropdown suggestions. |
| [AddCategoryDialog.kt](../../app/src/main/java/org/notifledger/app/ui/components/AddCategoryDialog.kt) | Searchable category picker that also accepts a typed account not present in the list. |
| [BulkChangeDialog.kt](../../app/src/main/java/org/notifledger/app/ui/components/BulkChangeDialog.kt) | Bulk edit dialog for optional date, payee, currency, and first-posting account. Blank fields mean “unchanged”; dates are validated; amounts are not editable in bulk. |
| [CategoryIcon.kt](../../app/src/main/java/org/notifledger/app/ui/components/CategoryIcon.kt) | Renders a Lucide icon by ID with fallback resolution; caches the known icon-ID set and exposes `warmCategoryIconRegistry()`. |
| [DateField.kt](../../app/src/main/java/org/notifledger/app/ui/components/DateField.kt) | `YYYY-MM-DD` text field with validation and a Material date-picker dialog. |
| [DonutChart.kt](../../app/src/main/java/org/notifledger/app/ui/components/DonutChart.kt) | Canvas donut chart with up to six slices plus “Other”, press-to-highlight, centre readout, legend rows, and slice hit-testing helpers. |
| [DropdownChip.kt](../../app/src/main/java/org/notifledger/app/ui/components/DropdownChip.kt) | Reusable assist-chip + dropdown menu shell used by sort and page-size controls. |
| [EditableSettingRow.kt](../../app/src/main/java/org/notifledger/app/ui/components/EditableSettingRow.kt) | Inline string setting card with change/save/cancel states. |
| [FilterRow.kt](../../app/src/main/java/org/notifledger/app/ui/components/FilterRow.kt) | Filter chip row and its dialogs: add, rename, change category, delete, and mode cycling (the ViewModel owns the cycle). Also shows the add button only while under the configured limit. |
| [IconPickerDialog.kt](../../app/src/main/java/org/notifledger/app/ui/components/IconPickerDialog.kt) | Searchable grid of Lucide icons, plus a “Default” choice that reports `null`. |
| [MainBottomBar.kt](../../app/src/main/java/org/notifledger/app/ui/components/MainBottomBar.kt) | Bottom navigation for Rules, Journal, Stats, Icons, and Settings, highlighting the current route. |
| [NotifLedgerTopAppBar.kt](../../app/src/main/java/org/notifledger/app/ui/components/NotifLedgerTopAppBar.kt) | Shared top app bar with a back arrow, title, and optional actions slot. |
| [OnboardingChecklist.kt](../../app/src/main/java/org/notifledger/app/ui/components/OnboardingChecklist.kt) | Setup checklist card with done/undone rows; hidden entirely when every item is done. |
| [PeriodLabel.kt](../../app/src/main/java/org/notifledger/app/ui/components/PeriodLabel.kt) | Formatting helpers for day, week, and month chart labels. |
| [PressTracking.kt](../../app/src/main/java/org/notifledger/app/ui/components/PressTracking.kt) | `Modifier.pressPositions` for reporting a pointer's current position while pressed, used by the interactive charts. |
| [SimulateNotificationDialog.kt](../../app/src/main/java/org/notifledger/app/ui/components/SimulateNotificationDialog.kt) | Title/text form that calls the suspend simulate callback and displays the result message. |
| [SpendingBarChart.kt](../../app/src/main/java/org/notifledger/app/ui/components/SpendingBarChart.kt) | Canvas bar chart for spending per period with a sparse x-axis. |
| [SpendingLineChart.kt](../../app/src/main/java/org/notifledger/app/ui/components/SpendingLineChart.kt) | Canvas line/area chart with press readout, dashed guides, axis labels, and geometry helpers for nearest-point selection. |
| [SwipeToDelete.kt](../../app/src/main/java/org/notifledger/app/ui/components/SwipeToDelete.kt) | Right-swipe-to-delete wrapper; can be disabled during selection mode and calls `onDelete` after the swipe settles. |
| [TransactionForm.kt](../../app/src/main/java/org/notifledger/app/ui/components/TransactionForm.kt) | The shared transaction editor: date, postings, note, optional details (payee, currency, default payment account and amount), suggestions, balance validation, and save/cancel. When a default payment account is supplied, it adds a balancing posting automatically. |
| [TransactionRow.kt](../../app/src/main/java/org/notifledger/app/ui/components/TransactionRow.kt) | Card row for the journal view: formatted date, payee, postings, category icon, swipe delete, tap to edit, long-press to select, and an accessibility delete action. |
| [TransactionTable.kt](../../app/src/main/java/org/notifledger/app/ui/components/TransactionTable.kt) | Horizontally scrollable table view: sortable header, one row per entry using the first posting's account/amount/currency, icon column, selection, and per-row delete. |

## UI utilities (`ui/util/`)

| File | Job |
| --- | --- |
| [DateMillis.kt](../../app/src/main/java/org/notifledger/app/ui/util/DateMillis.kt) | Converts `LocalDate` to/from picker milliseconds using UTC, matching Material's date picker convention. |
| [LifecycleUtil.kt](../../app/src/main/java/org/notifledger/app/ui/util/LifecycleUtil.kt) | `rememberListenerEnabled`: reads listener-enabled state and refreshes it on `ON_RESUME`. |

## Resources (`app/src/main/res/`)

| File | Job |
| --- | --- |
| [values/strings.xml](../../app/src/main/res/values/strings.xml) | Every user-facing string, plural, and label. |
| [values/colors.xml](../../app/src/main/res/values/colors.xml) | Launcher icon background colour. |
| [values/themes.xml](../../app/src/main/res/values/themes.xml) | Platform launch themes (light and dark) used before Compose draws. |
| [values-night/themes.xml](../../app/src/main/res/values-night/themes.xml) | Night variant of the launch theme. |
| [xml/notification_listener.xml](../../app/src/main/res/xml/notification_listener.xml) | Minimal notification-listener service metadata referenced by the manifest. |
| [xml/backup_rules.xml](../../app/src/main/res/xml/backup_rules.xml) | Excludes `filesDir/backups` from Android full backup. |
| [xml/data_extraction_rules.xml](../../app/src/main/res/xml/data_extraction_rules.xml) | Excludes `filesDir/backups` from cloud backup and device transfer. |
| [mipmap-anydpi-v26/ic_launcher.xml](../../app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml) | Adaptive launcher icon. |
| [mipmap-anydpi-v26/ic_launcher_round.xml](../../app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml) | Round adaptive launcher icon. |
| [drawable/ic_launcher_foreground.xml](../../app/src/main/res/drawable/ic_launcher_foreground.xml) | Foreground vector for the adaptive icon. |

## Repository-level files

| Path | Job |
| --- | --- |
| [app/build.gradle.kts](../../app/build.gradle.kts) | The Android app module: namespace/application ID, compile/target/min SDK, version, shared-test source-set wiring, Compose, release signing from environment variables, dependencies, Robolectric offline runtime jar, and test JVM flags. |
| [build.gradle.kts](../../build.gradle.kts) | Root plugin versions (AGP 9.5.3, Kotlin/Compose 2.5.0, KSP declared but not applied) and the `clean` task. |
| [settings.gradle.kts](../../settings.gradle.kts) | Plugin and dependency repositories, project name, and `include(":app")`. |
| [gradle.properties](../../gradle.properties) | JVM args, AndroidX, Kotlin style, and non-transitive R-class settings. |
| [gradle/wrapper/gradle-wrapper.properties](../../gradle/wrapper/gradle-wrapper.properties) | Gradle wrapper version (9.6.0). |
| [gradlew](../../gradlew), [gradlew.bat](../../gradlew.bat) | Gradle wrapper scripts. |
| [devenv.nix](../../devenv.nix) | Nix dev shell: Android SDK platform 37.1, build-tools 36.0.0, platform-tools, JDK 17, Kotlin, Gradle, helper scripts (`build`, `install`, `clear`), and the `GRADLE_USER_HOME` / `aapt2` overrides. |
| [devenv.yaml](../../devenv.yaml), [devenv.lock](../../devenv.lock) | devenv inputs and lockfile. |
| [.github/workflows/android.yml](../../.github/workflows/android.yml) | CI: debug build + JVM tests + compile instrumented tests on pushes/PRs to `develop`/`master`; signed release APK and GitHub release on `v*` tags. |
| [README.md](../../README.md) | User-facing overview, feature list, quick start, build instructions, project layout, and docs links. |
| [AGENTS.md](../../AGENTS.md) | Build rules, coding standards, design invariants, test policy, and non-goals. The authoritative contributor guide. |
| [demo.journal](../../demo.journal) | Fictional multi-month hledger journal used for screenshots and manual experimentation. |
| [docs/architecture.md](../architecture.md) | Mermaid diagrams of components, notification flow, quick-add, UI state, edits, data model, screens, and state storage. |
| [docs/wiki/README.md](README.md) | This wiki's home page. |
| [docs/transactions.ledger](../transactions.ledger) | Sample hledger journal data. |
| [docs/examples/](../examples/) | Example YAML files (`dnb.yaml`, `klarna.yaml`, `vipps.yaml`) kept as design illustrations. The app does not read these files, and per-bank parser configuration is an explicit non-goal. |
| [assets/readme/](../../assets/readme/) | Logo, badge, and README image assets. |
| [fastlane/metadata/android/en-US/](../../fastlane/metadata/android/en-US/) | F-Droid listing title, short description, and full description. |
| [fdroiddata/metadata/org.notifledger.app.yml](../../fdroiddata/metadata/org.notifledger.app.yml) | F-Droid build metadata for the current version. |
| [screenshots/](../../screenshots/) | Committed app screenshots. |
| [LICENSE.txt](../../LICENSE.txt) | GPL-3.0 license text. |

## Quirks worth knowing

- **`SettingsManager.kt` path vs package.** The file is at the app package root,
  but it declares `package org.notifledger.app.settings`. Imports therefore use
  `org.notifledger.app.settings.SettingsManager`.
- **`SettingsManager.kt` is in `settings/` conceptually but not on disk.**
  `SettingsCodecs.kt` is the only file under the `settings/` directory.
- **`MainSortControl.kt` is singular**, not `MainSortControls.kt`. The older
  diagram document sometimes uses the plural name.
- **KSP is declared at the root but not applied to `:app`.** No annotation
  processor (Room, Hilt, Moshi, etc.) runs in this module.
- **Rules are cached once at process start for the notification path.** The
  Rules screen writes the YAML file and reloads its own list, but
  `NotifLedgerApp.getCategorizationRules()` is not refreshed until the process
  restarts. The listener therefore uses the rules loaded at startup.
- **`docs/architecture.md` is diagram-first.** This wiki is the file-level map;
  if a name in a diagram lags the code, trust the source and this map.
