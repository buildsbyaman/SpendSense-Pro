# SpendSense Pro Feature and Routing Reference

This document describes the functional capabilities of SpendSense Pro and how they are routed, stored, and connected. It reflects the current implementation and intentionally excludes visual design, styling, layout, animations, and other UI/UX details.

## 1. Application Foundation

### Local-first operation

- SpendSense Pro is a local-first personal finance tracker.
- Financial data is stored in an on-device SQLite database (`spendsense_pro.db`, schema version 13).
- Normal finance tracking does not require an account, cloud service, or network connection.
- Schema migrations upgrade existing local data without discarding user records.
- Application state is hydrated from local storage at startup. Feature actions update the active state and persist the corresponding change to the database.

### Persisted ledger data

- Currency code, optional custom symbol, and optional decimal precision.
- Wallets and their saved order.
- Transactions and transfers.
- Custom categories, hidden built-in categories, and per-type category order.
- Budgets and their active date ranges.
- Subscriptions and their schedules.
- Stored currency conversion rates.

### Stored preferences

The following are stored outside the ledger database in `SharedPreferences` and local app files:

- Profile name.
- Avatar file reference and the sanitized avatar image.
- Appearance preference: system, light, or dark.
- Display refresh-rate preference: 90 Hz or 120 Hz where supported.
- Start-of-month day used for reporting periods.
- App Lock enabled flag.
- Reminder settings in a separate `reminders` preference store.

### Startup

- The database is opened, migrations run, preferences load, and ledger data is hydrated.
- The saved profile name determines whether onboarding is complete. If no name is saved, startup routes to onboarding.
- If a name is saved, startup routes to the main app with Home as the initial destination.
- Enabled reminders are rescheduled at startup.
- If App Lock is enabled and the device has a secure lock configured, authentication gates access on cold start and whenever the app returns from the background.

## 2. Navigation and Feature Connections

### Primary destinations

The bottom navigation has three primary destinations:

- Home
- History
- Wallets

Profile is opened from the profile avatar in the Home header.

### Home sections

Home contains four switchable tabs:

- Analytics (default)
- Budgets
- Subscriptions
- Categories

These are sections within Home, not separate top-level destinations.

### Profile routes

Profile opens these sub-screens and workflows:

- Currency settings and conversion.
- Notification/reminder settings.
- Backup, which opens the report export and encrypted full-backup screen.
- Restore, which opens the encrypted full-backup restore flow.

### Add/edit flows

- Transaction editor opens without an ID for creation and with a transaction ID for editing.
- Wallet editor opens without an ID for creation and with a wallet ID for editing.
- Category, budget, and subscription editors open as overlays from their Home sections.
- Editors return to the screen that opened them.
- System back follows the referrer first, then the logical parent, then Home.

### Cross-feature navigation

- Home opens the transaction editor, or the wallet editor when no wallets exist.
- Analytics drills into History with a category, transaction type, period, and an analytics referrer.
- History applies those values as active filters and returns to Analytics when a referrer is present.
- Wallet deletion and category changes propagate through the shared ledger data rather than through duplicated summary records.

## 3. Onboarding and Backup Restoration

### New-user onboarding

- Requires a non-empty profile name of up to 80 characters.
- Accepts an optional profile image from the device photo picker or file picker.
- Sanitizes and stores the selected avatar locally.
- Saves the profile name; the saved name is what marks onboarding as complete.
- Routes into the main application after completion.

### Restore during onboarding

- Allows an existing user to restore a SpendSense full backup without first creating an empty profile.
- Opens an encrypted SpendSense full backup and asks for its password.
- Shows a preview of the restored wallet, transaction, budget, subscription, currency, and preference data.
- Continues into the main application after a successful restore.
- There is no selective or merge-style import flow.

## 4. Home and Financial Summary

- Home derives its information from wallets and transactions; it does not keep separate summary records.
- The Home header shows the total balance, calculated as the sum of all current wallet balances.
- Home does not maintain a separate recent-activity list; full activity lives in History.

### Home tabs

- **Analytics** shows income, expense, net flow, category breakdown, wallet filters, and trend views for the selected period.
- **Budgets** shows category budgets, progress, over-budget state, and monthly/custom schedules.
- **Subscriptions** shows recurring expenses, billing dates for the selected month, and monthly-equivalent totals.
- **Categories** shows expense and income category lists, customization, hiding/restoring built-ins, and ordering.

### Connected actions

- The add action opens Wallet Editor in create mode when no wallets exist; otherwise it opens Transaction Editor.
- Transactions can be opened in Transaction Editor for editing.
- Category drill-downs open History with matching filters.
- Analytics, Budgets, Subscriptions, and Categories share the same ledger state and refresh after any mutation.

## 5. Wallet Management

Wallets are the account layer used by transactions, transfers, balances, subscriptions, report exports, and backups.

### Wallet records

Each wallet stores:

- Unique local ID.
- Name.
- Type: Bank, Card, Digital, or Cash.
- Opening balance, stored as an integer in minor currency units.
- Saved position in the wallet order.
- Optional card/account number ending: exactly four digits, allowed only for Bank and Card wallets.
- Optional statement day and payment due day: 1–31, allowed only for Card wallets.

The full card/account number is not stored in plain text. It is encrypted with a device-bound Android Keystore key, and only the last four digits are stored separately for display.

### Wallet balances

- A wallet's displayed balance is derived as:

  `opening balance + income − expenses + incoming transfers − outgoing transfers`

- Balances are recalculated from the stored transactions whenever the ledger is loaded.
- Creating a wallet accepts an opening balance.
- Editing a wallet accepts a current balance and adjusts the stored opening balance by subtracting the wallet's recorded activity.

### Wallet operations

- Create a wallet.
- Edit wallet details, balance, and optional card/bank fields.
- Reorder wallets; the saved order persists in each wallet's position.
- Delete a wallet.

### Wallet ordering and selection

- Wallets are always read in saved position order.
- There is no stored default-wallet flag.
- Transaction forms preselect the first wallet in the saved order.
- Subscription forms preselect a wallet only when exactly one wallet exists; otherwise the wallet link can remain empty.

### Wallet deletion

- Deleting a wallet permanently deletes every transaction in which that wallet is the source or destination.
- Subscriptions linked to the deleted wallet have their wallet link cleared.
- The wallet is then removed from storage.
- Transactions are not reassigned to another wallet, subscriptions are not reassigned, and balances are not merged.
- The UI warns how many linked transactions will be deleted.
- There is no separate rule preventing deletion of the final wallet.

### Connections

- Transactions debit or credit a selected wallet.
- Transfers connect a source wallet to a destination wallet.
- Subscriptions may reference a wallet for display and planning, but do not create transactions.
- History can filter by source or destination wallet.
- Analytics can filter by wallet and derive totals from wallet-linked transactions.
- Report exports and backups include wallet details.

## 6. Transactions and Transfers

### Supported transaction types

- **Expense**: subtracts the amount from one wallet.
- **Income**: adds the amount to one wallet.
- **Transfer**: subtracts the amount from a source wallet and adds it to a different destination wallet.

### Transaction records

Each transaction stores:

- Unique local ID.
- Title or note. When omitted, the selected category is used as the title.
- Positive amount in minor currency units.
- Type.
- Category. Transfers use the dedicated `Transfer` category.
- Date and time.
- Source wallet ID.
- Optional destination wallet ID for transfers.

### Creation and editing

- A transaction requires an amount greater than zero and an existing source wallet.
- A transfer additionally requires a destination wallet different from the source.
- Expense and income transactions use the active category list for that type.
- Saving writes the transaction row. Wallet balances are then recomputed from all stored transactions, so the balance effect is derived rather than maintained as a separate running total.
- Editing updates the transaction row; removing or adding the row changes the derived balances accordingly.
- Changing the transaction date changes its position in date-sorted results.

### Deletion

- Deleting an expense removes its negative effect from the wallet.
- Deleting an income removes its positive effect from the wallet.
- Deleting a transfer removes the debit from the source wallet and the credit from the destination wallet.
- The transaction row is removed from storage.

### Transfers

- Transfers keep both source and destination wallet references.
- The destination list excludes the selected source wallet.
- A transfer cannot be saved without two distinct wallets.

### Budget connection

- Budget progress is derived from current expense transactions.
- Saving or editing an expense updates budget progress automatically.
- Over-budget state is shown in the Budgets section.
- No separate warning dialog is raised while saving a transaction.

## 7. Transaction History

History is the full transaction query layer over the shared ledger.

### Capabilities

- Defaults to all time, newest first.
- Loads transaction pages of 60 rows as the list scrolls.
- Filters by type: all, expenses, income, or transfers.
- Filters by date: all time, today, last 7 days, this month, last 30 days, or last 3 months.
- Filters by one or more categories.
- Filters by one or more wallets, matching either the source or destination wallet.
- Filters by spend size: small, medium, large, or a custom minimum/maximum.
- Searches transaction title, category, and source/destination wallet name.
- Sorts by newest, oldest, highest amount, or lowest amount.
- Groups results by the user's local calendar day.
- Supports edit and delete actions for each transaction.
- Clears active filters back to the default all-time view.

### Analytics drill-down

When opened from an Analytics category, History receives and applies:

- The selected category.
- The Analytics flow type (expense or income).
- The selected reporting month, or no month restriction for all-time drill-downs.
- An analytics referrer for return navigation.

## 8. Categories

Categories are shared definitions used by transactions, budgets, subscriptions, History filters, Analytics grouping, report exports, and backups.

### Category sources

- Built-in expense categories.
- Built-in income categories.
- User-created expense categories.
- User-created income categories.
- Hidden built-in categories that are suppressed without deleting the application's built-in definitions.

### Category operations

- Create a category with a name of up to 40 characters, an icon identifier, and an optional color.
- Prevent duplicate names, ignoring case, within the same category type.
- Edit custom categories.
- Edit a built-in category by creating a custom category, hiding the original built-in name, and moving existing references to the new category.
- Delete or hide categories.
- Restore hidden built-in categories.
- Maintain independent saved orders for expense and income categories.

### Rename propagation

When a category is renamed:

- Transactions using the old name are updated.
- Expense budgets using the old name are updated.
- Expense subscriptions using the old name are updated.
- The saved category-order entry is updated so the category retains its position.
- If the source was a built-in category, the original built-in name is hidden.

### Delete propagation

When a category is removed:

- Transactions in that category are reassigned to `Others`.
- An expense budget in that category is moved to `Others`. If an `Others` budget already exists, the two limits are combined and the duplicate budget is removed.
- Expense subscriptions in that category are reassigned to `Others`.
- The saved category-order entry is removed.
- Custom category records are deleted.
- Built-in removal is recorded in the hidden-category collection.

### Reserved categories

- `Others` is the fallback category and cannot be renamed or deleted.
- `Transfer` is the dedicated category for transfers and is not part of the expense/income category lists.

## 9. Budgets

Budgets apply category limits to expense transactions.

### Budget records

Each budget stores:

- Unique ID.
- Expense category.
- Limit amount in minor currency units.
- Start date.
- Optional end date.
- Recurrence mode: monthly recurring or custom date range.

### Budget rules

- Only expense categories are eligible.
- Only one budget can exist per category, ignoring case.
- The end date cannot precede the start date.
- A custom budget requires an end date.
- A monthly recurring budget repeats within each reporting period and is clipped to the budget's own start and end dates.
- A custom budget uses its own start and end dates.

### Progress calculation

- The Budgets section can show a reporting month or all budgets.
- In the month view, budgets whose active range overlaps that month are included.
- Monthly recurring budgets use the overlap between the reporting period and the budget's active dates.
- Custom budgets use their own active dates.
- Spent amount is the sum of matching expense transactions in the applicable range.
- Progress exposes spent, remaining, over-budget amount, capped progress fraction, capped percentage display, actual percentage, and over-budget state.
- Editing transactions or budgets updates progress automatically because it is derived.
- The Budgets section can filter by schedule type (monthly/custom), over-budget state, and lifecycle (active, upcoming, ended).

### Connections

- Category renames and deletions update budget category references.
- Report exports can include budget limits, active dates, and related planning data.
- Restores replace budget data from the backup.

## 10. Subscriptions

Subscriptions define recurring expenses for planning and review. They do not automatically create transactions.

### Subscription records

Each subscription stores:

- Unique ID.
- Name of up to 60 characters.
- Amount greater than zero in minor currency units.
- Cycle: weekly, monthly, quarterly, or yearly.
- Expense category.
- Optional wallet link.
- Start date.
- Optional end date.
- Active/paused state.

### Operations

- Create, edit, pause/resume, and delete subscriptions.
- A subscription requires a name and a positive amount.
- The end date cannot precede the start date.
- Wallet linkage is optional.
- Subscription lists and monthly schedule entries are derived from the stored subscription definitions.

### Scheduling and display

- Billing dates for a selected reporting month are derived from the start date, cycle, active state, and optional end date.
- Monthly and quarterly schedules preserve the intended day of month and clamp to the final day of shorter months.
- Weekly and yearly schedules follow their respective cycles.
- Billing stops after the optional end date.
- The Subscriptions section shows upcoming billing dates and a monthly-equivalent total derived from each subscription's cycle.
- Subscriptions are planning records only. They do not debit wallets and do not generate expense transactions.
- Users log actual charges as normal expense transactions.

### Dependency handling

- Deleting a subscription does not affect any transactions.
- Deleting a wallet clears the subscription's wallet link.
- Renaming or deleting a category updates linked subscription category references.

## 11. Analytics

Analytics derives all metrics from the central transaction collection.

### Scope and filters

- Scope: by reporting month or all time.
- Flow type: expenses or income.
- Optional multi-select wallet filter; no selected wallets means all wallets.
- Transfers are excluded from income, expense, and category analysis.
- Quick-jump months include recent months, the selected month, and months that contain activity.

### Snapshot calculations

- Total income and total expenses for the selected period.
- Net flow as income minus expenses.
- Active flow total and transaction count for the selected flow type.
- Total non-transfer transaction count.
- Category slices with amount, transaction count, share fraction, and rounded percentage, sorted by amount.
- For a selected month, the previous month's total for the same flow type and the percentage delta. The delta is unavailable when the previous total is zero.
- All-time scope has no previous-period comparison.

### Trend views

- Trend ranges: 1M, 2M, 3M, 6M, 1Y, All, and Custom.
- 1M uses weekly buckets within the reporting month.
- 2M–1Y use monthly buckets.
- All uses monthly buckets across the activity range.
- Custom ranges use daily buckets for up to 14 days, weekly buckets for up to 45 days, and monthly buckets beyond that.
- Chart style can be a line chart or a bar chart.
- Reporting months respect the saved start-of-month day.

### Connections

- Analytics requires ledger data; empty states offer to add a transaction.
- Selecting a category routes to History with matching type, category, and period filters.
- Category colors and icons come from the shared category system.

## 12. Profile and Preferences

### Profile management

- Store and edit the user's name; names are limited to 80 characters.
- Select an avatar from the device photo picker or file picker.
- Sanitize and store the avatar as a local file.
- Remove the avatar when requested.
- Profile name and avatar are included in JSON report exports when preferences are selected, and in encrypted full backups.

### Appearance and display

- Appearance options: system, light, and dark.
- Refresh-rate options: 90 Hz and 120 Hz where the display supports them.
- The preferences persist across launches and are restored at startup.

### Start of month

- The start-of-month day is configurable from 1 to 31.
- It controls reporting months for Home, Analytics, Budgets, History's “this month” filter, exports, and other month-based calculations.
- The selected day is clamped to the final day of shorter months.

### Notifications and reminders

- Reminder types: expense check-in, daily wrap-up, and bills & spending.
- Frequencies: daily, weekdays, weekends, and weekly.
- Weekly reminders use a selected day of the week.
- Alert styles: sound & banner, or silent.
- Optional “skip if logged today” behavior.
- Reminders are persisted separately, scheduled with exact-alarm support, restored after reboot and time changes, and rescheduled at startup.
- A reminder is cancelled when reminders are disabled or all data is deleted.

### App Lock

- Can be enabled only when the device has a secure screen lock configured.
- Uses the operating system's biometric or device-credential prompt.
- Requires authentication to enable or disable the lock.
- Locks when the app leaves the foreground.
- Requests authentication on cold start and when returning to the foreground.
- Enables `FLAG_SECURE` while the lock preference is active and a secure device lock exists.
- The lock flag is stored in app preferences.

### Backup and restore entry points

- Backup opens the export screen, which supports report exports and encrypted full backups.
- Restore opens the encrypted full-backup restore flow.

### Delete all data

- Available from Profile after confirmation.
- Deletes all ledger tables: transactions, wallets, custom categories, hidden categories, category order, budgets, subscriptions, and currency rates.
- Resets currency settings to INR with no custom symbol or precision.
- Clears profile preferences, reminders, all saved avatars, and demo-mode state.
- Resets in-memory state and sends the user back through onboarding because the saved profile name is removed.

### Development-only demo data

- Development builds can unlock a demo-data toggle from Help & feedback.
- The demo dataset replaces finance data with sample wallets, transactions, budgets, and subscriptions while preserving the current profile and currency.
- Turning demo mode off restores the personal ledger snapshot saved before demo mode was enabled.
- Encrypted full backups use the saved personal ledger even while demo mode is active.
- Demo tooling is not part of the normal production finance flow.

## 13. Currency Management

### Currency selection

- Choose a preset currency or define a custom currency code, symbol, and decimal precision from 0 to 4 digits.
- Save only symbol/code/precision changes without altering numeric amounts.
- Optionally convert all stored financial amounts using a positive user-supplied exchange rate.
- A same-code change is allowed only when conversion is off and the symbol or precision changes.
- Invalid, non-positive, or over-precise rates are rejected.

### Conversion scope

When conversion is requested, the rate is applied to:

- Wallet opening balances.
- All transaction amounts.
- Budget amounts.
- Subscription amounts.

Stored conversion rates are saved as source/target decimal strings. An optional inverse rate can also be stored.

### Conversion safeguards

- Converted amounts are rounded half-up to the target currency's decimal precision.
- Transactions, budgets, and subscriptions are rejected if conversion would round them to zero.
- Converted amounts that exceed the supported range are rejected.
- After conversion, the ledger is reloaded from local persistence so every dependent feature uses the converted values.

## 14. Export and Backup

### Report exports

- Supported formats: CSV and JSON.
- Selectable sections:
  - Transactions.
  - Wallets & order.
  - Categories, budgets & plans.
  - Preferences.
  - Summary totals.
- Selectable transaction columns: date, title, type, category, amount, currency, wallet, and destination.
- Date presets: all dates, this month, last 30 days, or a custom range.
- Transaction filters: type, wallet, category, and search text.
- The date filter limits exported activity; wallet balances in the export retain their current values.
- Exports are saved through the Android file picker as a user-named file.
- JSON exports can include preference data and the avatar.

### Encrypted full backup

- Created with “Save full backup” from the export screen.
- Writes an encrypted JSON envelope with:
  - Format identifier `spendsense-encrypted-backup`.
  - Version 1.
  - Salt and nonce.
  - AES-GCM ciphertext.
- Key derivation uses PBKDF2-HMAC-SHA256 with 600,000 iterations.
- The backup password must contain at least 12 characters.
- The encrypted file is limited to 16 MB.
- The backup contains ledger data, currency settings, rates, preferences, reminders, the avatar if present, and saved wallet card/account numbers.
- Saved wallet numbers are included inside the encrypted backup payload.

## 15. Restore and Data Replacement

- Restore accepts the encrypted JSON file created by “Save full backup.”
- The selected file is read with a 16 MB cap.
- The envelope format and version are validated before decryption.
- The user enters the backup password and reviews a preview of wallets, transactions, budgets, subscriptions, currency, and preferences before confirming.
- Confirming a restore replaces the entire ledger; it does not merge with existing data.
- Restore replaces:
  - Wallets, transactions, and wallet order.
  - Custom categories, hidden categories, and category order.
  - Budgets and subscriptions.
  - Currency settings and stored rates.
- Restore applies included profile settings and reminders:
  - Name, appearance, refresh rate, start-of-month day, and App Lock flag.
  - Avatar, which is written back to local storage.
  - Reminder settings, which are resaved and rescheduled or cancelled.
- Saved wallet numbers are re-encrypted with the current device's key.
- Restore validates IDs, amounts, wallet references, budget uniqueness, date ranges, and wallet-number formats.
- If demo mode is active, a restore applies the backup and then exits demo mode.

## 16. Data Relationships

- **Profile** → onboarding completion, currency display, appearance, reporting month, reminders, backup preferences.
- **Wallets** → transactions (source), transfers (source and destination), subscriptions (optional planning link), Home total balance, exports, backups.
- **Categories** → expense/income classification, budgets, subscriptions, History filters, Analytics grouping, exports, backups.
- **Transactions** → derived wallet balances, Home analytics, History, budget progress, Analytics, exports, backups.
- **Budgets** → category expense limits, reporting-month progress, over-budget display.
- **Subscriptions** → recurring-expense planning, monthly schedule display, monthly-equivalent totals.
- **Currency conversion** → wallet opening balances, transaction amounts, budget amounts, subscription amounts, stored rates.
- **Backup/restore** → full replacement of ledger records, currency settings, preferences, reminders, avatar, and wallet numbers.

## 17. Persistence and Integrity Rules

- Money is stored as integer minor units. The currency's decimal precision determines how those units are formatted and converted.
- Wallet balances are derived from opening balances plus stored transaction effects.
- Transactions are stored in the database and read newest-first by date and ID.
- Wallet order is stored in each wallet's position.
- Expense and income category order is stored independently from the category records.
- Hidden built-in categories are stored separately so a built-in definition can be suppressed without changing application constants.
- Wallet card/account numbers are encrypted with an Android Keystore key; only the last four digits are stored in plain text.
- Database migrations are additive and preserve existing user data.
- Indexed lookup fields include transaction date, source wallet, destination wallet, category/type/date, amount/date, budget category, subscription wallet, and subscription start date.
- Multi-record mutations run inside atomic SQLite transactions.
- Generated IDs are local and require no server coordination.
