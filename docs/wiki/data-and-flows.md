# Data, state, and runtime flows

This page answers three questions:

1. What data is stored where, and which class owns it?
2. What happens on the notification, manual-entry, edit, and undo paths?
3. How does the UI derive what is on screen?

File-level descriptions live in [source-map.md](source-map.md). For Mermaid
sequence diagrams of the same flows, see [architecture.md](../architecture.md).

## Storage map

### The journal file (transaction source of truth)

| Property | Detail |
| --- | --- |
| Location | A user-chosen `content://` document URI, selected with Android's Storage Access Framework. The URI string is stored in DataStore as `journal_path`. |
| Owner | `JournalRepository` is the only class that reads or writes it. |
| Format | Plain hledger text, parsed and formatted by the pure `JournalWriter`. |
| Read path | `JournalRepository.read` → `ContentResolver.openInputStream`; parsed by `JournalSession.refresh` or `RawJournalViewModel`. |
| Write path | Read the current content, produce new content with `JournalWriter`, write a backup, then overwrite with `ContentResolver.openOutputStream(uri, "wt")`. |
| Recovery copies | Before every overwrite (when the existing content is non-blank), the previous content is written to `filesDir/backups/journal_backup_yyyyMMdd_HHmmss_SSS.txt`. The newest 10 are kept; backup failure aborts the journal write. |
| Backup exclusion | `filesDir/backups` is excluded from Android cloud backup and device transfer by the XML rules in `res/xml/`. Backups are for manual recovery only and are never merged back automatically. |

### DataStore Preferences (`"settings"`)

Defined and owned by `SettingsManager`; codecs live in `SettingsCodecs`.

| Key | Type / format | Default | Used by |
| --- | --- | --- | --- |
| `journal_path` | string (`content://` URI) | `""` | journal repository callers, raw journal, settings, listener |
| `default_account` | string | `assets:bank:checking` | quick add, notification money leg, settings, simulation |
| `default_currency` | string | `NOK` | quick add, notification currency, settings, simulation |
| `notification_sources` | comma-separated package names | empty | listener allowlist, sources screen |
| `display_mode` | `journal` or `table` | `journal` | Main screen, settings |
| `color_source` | `dynamic` or `builtin` | `dynamic` | `MainActivity` theme |
| `black_background` | boolean | `true` | `MainActivity` theme |
| `undo_buffer_size` | integer, clamped 1–50 | `20` | `JournalHistory` limit |
| `sort_order` | stored `SortOrder` string | `newest_first` | Main screen |
| `page_limit` | integer | `20` | Main pagination |
| `filter_row_limit` | integer, minimum 1 | `5` | Main filter row and settings |
| `category_icons` | newline-separated `account<TAB>iconId` | empty | Main list/table icons, category-icons screen |
| `processed_notification_ids` | newline-separated IDs made from `postTime` and `key` joined by a pipe | empty | listener dedup, capped at 200 entries |

Settings setters are `suspend` functions. The notification path reads them with
suspend getters, so it never needs `runBlocking`.

### Internal files (`filesDir`)

| Path | Owner | Contents |
| --- | --- | --- |
| `rules/categorization.yaml` | `RuleIO` | Ordered list of `{match, account}` rules. Loaded at process start into `NotifLedgerApp.cachedRules` for the listener; the Rules screen also reads/writes it directly. |
| `filters/filters.yaml` | `FilterIO` | Ordered list of `{label, account, mode}` filter chips. Loaded by `MainViewModel`; saved after every chip change. |
| `logs/notifledger.log` | `AppLogger` | Append-only text log. If larger than 1 MB at app startup, it is copied to `notifledger.log.1` and truncated. |
| `backups/journal_backup_*.txt` | `JournalRepository` / `JournalBackup` | Pre-write journal snapshots; newest 10 kept. |

### Process-lifetime state (lost when the process dies)

| State | Owner | Notes |
| --- | --- | --- |
| Parsed journal entries | `JournalSession` (`entries`, `isLoading`) | Shared by Main, QuickAdd, Statistics, CategoryIcons, Rules, and others. Rebuilt by `refresh()` or replaced by `apply()` after a write. The file remains the source of truth. |
| Undo/redo history | `JournalHistory` (`canUndo`, `canRedo`) | Complete before/after journal strings. Not persisted. Shared by all journal writers in the process, including the listener. |
| Rule cache | `NotifLedgerApp.cachedRules` | Loaded once in `onCreate`; edits from the Rules screen do not update it until the process restarts. |
| Log entries and subscribers | `AppLogger` | In-memory ring of 500 entries plus listener callbacks; the file sink is optional. |
| Listener queue and worker | `NotifListener` | `Channel.UNLIMITED` plus one IO coroutine. |
| Settings/UI flows | ViewModels and Compose state | Derived from DataStore, `JournalSession`, and local UI state. |

## Startup sequence

1. `NotifLedgerApp.onCreate` creates `filesDir/logs`, attaches `AppLogger` to
   `notifledger.log` (rotating if over 1 MB), and logs the start.
2. It constructs `SettingsManager` over the `"settings"` DataStore, loads the
   categorization-rule cache from disk, posts the persistent listener-status
   notification, and launches a warm-up of the Lucide icon registry on
   `writeScope`.
3. `MainActivity.onCreate` enables edge-to-edge, collects `color_source` and
   `black_background` to build `NotifLedgerTheme`, requests
   `POST_NOTIFICATIONS` on Android 13+ if not granted, and creates the
   `NavController` with `Main` as the start destination.
4. `MainViewModel` collects the settings flows, loads filters, sets the
   `JournalHistory` limit from `undo_buffer_size`, and calls `reload()` whenever
   the journal path changes. The Main screen also reloads on every `ON_RESUME`,
   which picks up journal changes written by the notification listener.
5. The notification service can be created independently by Android. When it
   connects, it re-posts the status notification and enqueues still-active
   notifications for processing.

## Notification capture path

Call path:

```text
NotificationListenerService.onNotificationPosted(sbn)
  → NotifListener.channel.trySend(sbn)
  → one IO worker: NotifListener.handleNotification(sbn)
      → NotifLedgerApp.getAllowedNotificationPackages()
      → NotifLedgerApp.getJournalUri()
      → NotifLedgerApp.getProcessedNotificationIds()
      → NotificationDedup.add(...)
      → read android.title / android.text
      → NotifLedgerApp.getDefaultAccount / getDefaultCurrency / getCategorizationRules
      → NotificationHandler.processNotification(...)
          → matchCategory(title, rules)
          → ParserEngine.parse(...)
          → or NotificationHandler.createBestEffortTransaction(...)
      → JournalRepository.appendRaw(path, tx)
      → settings.setProcessedNotificationIds(updatedRaw)
```

Details and edge cases:

- **Capture is allowlist-only.** An empty allowlist drops everything; there is
  no global capture.
- **The listener returns immediately.** `onNotificationPosted` only enqueues;
  dedup, parsing, categorization, and the write happen on the single IO worker,
  so the main looper is not blocked.
- **A journal URI is required.** Without one, the notification is dropped with
  a warning log.
- **Dedup is persisted only after a successful write.** `NotificationDedup.add`
  returns `null` for a seen `postTime|key`; a new ID yields the updated state.
  That state is written to DataStore after `appendRaw` succeeds. A failed write
  leaves the ID unseen so a later replay can retry it.
- **Dedup keeps the newest 200 IDs.** The ID is built from notification
  `postTime` and `key`.
- **Title is required; text may be empty.** Missing title drops the
  notification. Only the title and text are used for parsing; raw notification
  text is never logged or persisted. Logs record the package and success/failure.
- **Categorization uses the title only.** Rules are checked in order; the first
  valid regex that matches the title wins (case-insensitive). A malformed regex
  is skipped with a warning. No match falls back to `expenses:unknown`.
- **No amount still writes an entry.** `processNotification` falls back to
  `createBestEffortTransaction`, which writes the title as payee with two empty
  postings; `JournalWriter.format` replaces both blank amounts with `0.00`. The
  notification is never dropped for low confidence.
- **The money leg uses the default payment account.** The expense leg uses the
  matched rule account or `expenses:unknown`; the second posting is the default
  payment account with a blank amount, which the writer auto-balances.
- **Rules are cached at process start.** Editing rules in the UI writes the YAML
  file, but the listener's cache refreshes only after a process restart.
- **Reconnect replay.** `onListenerConnected` re-posts the status notification
  and enqueues all `activeNotifications` sorted by `postTime`. Dedup prevents
  duplicate entries for notifications that were already processed.
- **Listener disconnect** hides the status notification; the persistent
  notification is otherwise required to keep the listener alive and must not be
  removed.

## Manual quick-add path

```text
QuickAddScreen (TransactionForm)
  → QuickAddViewModel.addTransaction(tx)
      → app.writeScope.launch
      → settings.journalPath.first()
      → JournalRepository.append(path, tx)
          → JournalWriter.appendToContent(...)
          → backup + overwrite
          → JournalHistory.record(...)
      → JournalSession.apply(result.entries)
      → uiMessage = "Saved" or "Save failed — see Logs"
```

- The form starts with today's date, `expenses:unknown`, the default currency,
  and the default payment account. `TransactionForm` automatically appends a
  balancing payment posting when a default payment account is supplied; the
  user can expand details to override payee, currency, and payment account or
  amount.
- Quick add and the notification path produce the same `Transaction` type and
  write through the same repository. The `source` field is not persisted, so
  entries are indistinguishable once written.
- `QuickAddViewModel` uses `app.writeScope` rather than `viewModelScope` for the
  write. On success it applies the reparsed entries to the shared
  `JournalSession`.

## Edit, delete, bulk change, and undo

- Entries are addressed by `lineOffset`, the line index of the entry in the
  journal file. Every write re-parses the whole file and returns fresh
  `JournalEntry` objects with updated offsets; the ViewModel applies those to
  `JournalSession`.
- **Edit:** the Main list opens `EditTransactionDialog`, which reuses
  `TransactionForm` without a default payment account. Saving calls
  `JournalRepository.replace(path, offset, tx)`.
- **Delete:** swipe-to-delete on a list row, the trash button in the table, or
  the accessibility delete action calls `JournalRepository.delete(path, offset)`.
  Swipe is disabled while selection mode is active.
- **Bulk change:** long-press selects rows; `BulkChangeDialog` collects optional
  date, payee, currency, and first-posting account. Blank fields leave that
  field unchanged, amounts are not editable in bulk, and the note is preserved.
  `MainViewModel.changeTransactions` builds a map of offset → transaction and
  calls `JournalRepository.replaceMany`, which applies replacements bottom-up so
  earlier line offsets stay valid.
- **Undo/redo:** every successful journal mutation except `restore` records
  `(before, after)` in `JournalHistory`. Undo calls
  `JournalRepository.restore(path, expected = current, restore = previous)`.
  `restore` first checks that the file still equals the expected content. If the
  file changed outside the app, the restore is skipped, the history is cleared,
  and the UI reports it. Redo is the same mechanism in the other direction.
  History is in memory only, is shared by all writers (including the listener),
  and is cleared when the journal path changes.
- **Failure reporting:** repository methods return `null` or `false` on read,
  backup, or write failure; ViewModels turn that into snackbar messages and the
  repository logs the details. There is no read-back verification after a write
  (an accepted residual).
- **Backups:** every overwrite path, including `restore`, goes through the same
  backup-first write. If the backup cannot be written, the journal is left
  untouched and the operation fails.

## Main screen state and rendering

`MainViewModel.entryPage` is the single rendering pipeline:

```text
JournalSession.entries
  + sortOrder (DataStore)
  + pageLimit (DataStore)
  + filters (filters.yaml)
  + page (local UI state)
      → EntryList.visible(...)
          → FilterMatcher (include/exclude accounts)
          → EntrySorting (comparator)
          → slice one page, clamp page number
      → EntryPage(entries, page, pageCount)
```

- **Filters:** `INCLUDE` means any posting touches an included account;
  `EXCLUDE` means no posting touches an excluded account; `OFF` does nothing.
  Account matching also matches sub-accounts (`expenses:food` matches
  `expenses:food:restaurant`). Include sets are unioned, then excludes subtract.
  Chips are saved in `filters/filters.yaml`. The filter-row limit is enforced
  when adding and when the limit setting is lowered; `showCategoryFilter` reuses
  an existing chip or drops the oldest chip when the row is full.
- **Sorting:** `SortOrder` maps to a column and direction. Amount sorting uses
  the first posting's amount with blank treated as zero; text sorts are
  case-insensitive with a newest-date tie-breaker. Table headers use
  `EntrySorting.toggle` and show the active direction. Changing sort resets the
  page to 0.
- **Paging:** `EntryList` clamps the requested page into `0..pageCount-1`, so a
  shrinking list never shows an out-of-range page. The list and table share the
  same page. Changing page size or filters resets the page.
- **Display mode:** `Journal` renders `TransactionRow` cards; `Table` renders
  `TransactionTable`. Both use the same `EntryPage`, so switching views does not
  reorder or drop entries.
- **Selection and edit state:** selection offsets and the editing index live in
  `MainScreen` composable state. Selection is cleared whenever the entry list
  changes; the edit index is reset if it falls out of range.
- **Icons:** the category-icon map comes from DataStore. `CategoryIcons.iconFor`
  looks at the first posting's account and walks parent accounts
  (`expenses:food:restaurant` → `expenses:food` → `expenses`) until it finds a
  non-blank icon ID; `CategoryIcon` renders the Lucide icon or falls back to
  `shapes` when the stored ID is unknown.
- **Reloading:** Main reloads the journal on resume. The listener does not
  update `JournalSession` directly, so a notification written while the UI is
  open becomes visible on the next resume; manual writes update the session
  immediately.

## Settings, theme, and secondary screens

- **Settings:** `SettingsViewModel` exposes DataStore flows and writes through
  `app.writeScope`. The Settings screen can pick a new journal file (persisting
  read/write URI permission), switch display mode, choose dynamic colours or the
  built-in theme with an optional pure-black dark background, change defaults,
  set the filter-row limit and undo-buffer size, open the sources and logs
  screens, and open the test-notification dialog.
- **Test notification:** `SettingsViewModel.simulateNotification` calls
  `ParserEngine.parse` directly with a hardcoded `expenses:unknown`, bypassing
  categorization rules and the listener. This is a known, accepted shortcut. It
  appends through the same repository and updates the session.
- **Theme:** `MainActivity` collects `color_source` and `black_background` and
  passes them to `NotifLedgerTheme`. Dynamic colour is used only on Android 12+
  when selected; the black-background option applies AMOLED surfaces to dark
  schemes.
- **Rules:** the Rules screen reads/writes the YAML through `RuleIO` and shows
  its own list. The listener cache is separate and process-lifetime, as noted
  above.
- **Sources:** the Sources screen resolves labels for allowlisted packages and
  queries launcher apps through `PackageManager`. The allowlist itself is stored
  as comma-separated package names in DataStore.
- **Logs:** `AppLogger` keeps the newest 500 entries in memory and streams
  snapshots to subscribers. The Logs screen can filter by level, switch to the
  raw file, and clear memory plus the file.
- **Category icons:** the screen tracks a map of accounts to icon IDs
  (a blank ID means “tracked but no icon chosen yet”). Available accounts come
  from journal postings, rule accounts, and typed input. Removing an account
  removes it from the map.
- **Statistics:** entries are filtered by selected accounts and a period
  (presets, recent months, or a custom range). `Statistics.dominantCurrency`
  picks the most frequent non-blank expense currency (ties broken
  lexicographically); category and period totals are computed for that currency
  only. Tapping a donut slice or legend row asks the Main ViewModel to add a
  category filter and pops back to Main.

## Navigation map

Routes are declared in `Screen.kt` and wired in `NotifLedgerNavGraph.kt`.

```text
Main (start)
├── FAB → QuickAdd
├── bottom bar → CategorizationRules
├── bottom bar → RawJournal (read-only)
├── bottom bar → Statistics ──(category tap adds Main filter and pops back)
├── bottom bar → CategoryIcons
├── bottom bar → Settings
│                 ├── → NotificationSources
│                 ├── → Logs
│                 └── → SimulateNotificationDialog (not a route)
├── onboarding checklist → journal picker / Settings / NotificationSources
└── row click → edit dialog; long-press → selection → bulk-change dialog
```

The bottom bar has Rules, Journal, Stats, Icons, and Settings. QuickAdd, Logs,
and NotificationSources are reached from other places, not the bottom bar.
Statistics resolves the Main back-stack entry's `MainViewModel` so the filter
added from a chart is the same state the Main screen reads.

## Concurrency and write boundaries

- **Journal writes are serialized.** `JournalRepository` wraps every public
  operation in one `Mutex`, including reads, so notification writes and UI
  edits cannot interleave. The actual resolver work runs on `Dispatchers.IO`.
- **The notification path has one worker.** `NotifListener` uses an unbounded
  channel and a single consumer coroutine; ordering follows enqueue order, and
  active notifications are enqueued sorted by post time.
- **Most ViewModels write on `app.writeScope`**, a `SupervisorJob` +
  `Dispatchers.IO` scope owned by the Application. `MainViewModel` uses its own
  `viewModelScope` for settings updates and filter persistence. DataStore itself
  serializes its updates.
- **Session updates are in memory.** Successful writes return reparsed entries
  which the ViewModel applies. The listener path writes the file but does not
  touch `JournalSession`; the Main screen catches up on resume.
- **Logging is thread-safe.** `AppLogger` guards memory with a lock and file
  appends with a separate lock; listeners are notified outside the entry lock.
- **Error policy:** boundaries log and return `null`/`false` rather than
  throwing. The few catch-and-default blocks in `NotifLedgerApp` are deliberate
  fallbacks for the listener path; don't spread that pattern into core logic.

The design invariants and non-goals behind these choices — no DI, no database,
no bank APIs, no ML categorization, no per-bank parser configuration, append-only
diffable journal text, user-selected allowlist, and no approval gate — are
documented in [AGENTS.md](../../AGENTS.md).
