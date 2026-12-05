# Gym Management App: v2 plan

> **Status: done.** All milestones 13–22 are delivered in v2.0 (see README and ARCHITECTURE §13).

v1 (milestones 1-12) is done: members, plans, subscriptions, payments, check-in, dashboard,
receipts, CSV export, settings, packaged `GymManagement.exe`. See [ARCHITECTURE.md](ARCHITECTURE.md).

v2 adds the features chosen on 2026-12-05. Each one solves a real day-to-day problem at the gym.

---

## 1. Features

| # | Feature | Problem it solves |
|---|---|---|
| A | **Plans as cards** | The Plans screen is easier to read as cards than as a table. |
| B | **Discounts / special prices** | Students, families and promotions pay less than the plan price. |
| C | **Faster check-in with member cards** | Typing names is slow. A USB scanner reads a QR code on a printed card. |
| D | **WhatsApp reminders** | Members forget to renew or to pay what they owe. |
| E | **Expenses and profit** | Revenue alone doesn't show if the gym makes money. |
| F | **Automatic backups** | One file holds everything; a dead disk would lose all data. |
| G | **Dark / light mode** | Comfort, and the jury sees a modern UI. |
| H | **French / English interface** | The gym staff work in French; the jury may prefer English. |

### Decisions taken

| Question | Decision | Why |
|---|---|---|
| Cards on which screen? | **Plans** screen only | Members stays a table (search and many rows). |
| How to send reminders? | **WhatsApp click**: a button opens WhatsApp with the message pre-written; the admin presses Send | Free, no account, no API key, nothing to configure. |
| How to scan member cards? | **USB barcode/QR scanner** | It acts like a keyboard: it types the code + Enter into the check-in search box. No camera library needed. |
| Language | **Switchable FR / EN** in Settings | Every text comes from a translation file. |

---

## 2. Feature details

### A. Plans as cards
- The Plans screen shows one card per plan: name, duration, price, and the number of members currently on it.
- Each card has **Edit** and **Delete** buttons. The **Add plan** button opens a dialog.
- Add and edit reuse the dialog pattern (`Dialogs.show`), so the side form goes away.
- The rules stay the same: unique name, and a plan in use can't be deleted.

### B. Discounts
- The Subscribe / Renew dialog gets a **Discount** field, entered as an amount or a percentage.
- **Final price** = plan price − discount. It can't go below 0, and it's shown live in the dialog.
- `subscription.price` already stores the price actually charged, so balances and revenue need no change.
  A new column, `subscription.discount`, records the discount so the Details window can show "250.00 (−50.00)".

### C. Member cards and scanner check-in
- Each member gets a **member code** built from their id, for example `M000123`. It's computed, so no column is needed.
- **Print card:** a new button on Members prints the member's name, code and a **QR code** (to "Microsoft Print to PDF" or a card printer).
  QR generation uses **ZXing core**, the only new library.
- **Check-in:** the search box also matches member codes. The scanner types `M000123` and Enter, which checks the member in with no clicks.
- **Second check-in the same day:** the app asks "already checked in at 18:30, check in again?" instead of saving it silently.

### D. WhatsApp reminders
- A new **Reminders** list, reached from the Dashboard or the sidebar, shows:
  - members whose subscription expires within 7 days, or expired in the last 7 days
  - members with a balance due
- Each row has a **WhatsApp** button. It opens `https://wa.me/<number>?text=<message>` in the browser or WhatsApp Desktop with the message filled in.
- **Phone numbers:** a local number like `0612345678` becomes `212612345678`. The country code is a setting, default 212.
- **Message:** a translated template with the name, end date and amount due.
- **Avoid double reminders:** sending stores `member.last_reminded_at`, and the list shows "Reminded 2 days ago".
- No member data is sent anywhere else: only through the admin's own WhatsApp.

### E. Expenses and profit
- **Expenses screen** (new sidebar entry): add, edit and delete expenses with date, category (Rent, Salaries, Equipment, Utilities, Other), amount and note.
  It filters by date range and shows the total.
- **Dashboard:**
  - a new **Profit this month** card (revenue − expenses)
  - the revenue chart shows revenue and expenses side by side for each month

### F. Automatic backups
- **When:** on startup, if the last backup is older than 24 hours, the app makes a new one.
- **How:** SQLite `VACUUM INTO`, which gives a consistent copy even while the app is open.
- **Where:** a backup folder, by default `%APPDATA%\GymManagement\backups`.
  It can be changed in Settings, for example to a USB key or OneDrive folder.
- **How many:** the last **14** backups are kept; older ones are deleted.
- **Settings** shows the folder, the last backup date and a **Backup now** button.
- **Restore** stays manual, as described in the README: close the app and copy a backup over `gym.db`.

### G. Dark / light mode
- `style.css` moves all colors into named color variables, so `.root` sets them once.
- `dark.css` only overrides those variables.
- The inline color styles in FXML and controllers (red error text and so on) are replaced by classes like `.error-text` and `.success-text`, so both themes work.
- There's a toggle in Settings, it's saved, and it applies immediately.

### H. French / English
- `messages_en.properties` and `messages_fr.properties` hold every visible text.
- **FXML** uses `text="%members.title"` and is loaded with the chosen bundle.
- **Controllers** use `I18n.t("key", args...)`.
- **Status labels** (Active, Expired…), the plan-card texts, receipts, reminder messages and CSV headers are all translated.
- The language is chosen in Settings, saved, and applies immediately by reloading the main window.
- Dates stay `yyyy-MM-dd` in both languages, so there's no ambiguity.

---

## 3. Data changes: database migrations

v1 creates tables with `CREATE TABLE IF NOT EXISTS`, which can't add columns to an existing `gym.db`.
v2 adds **versioned migrations**, so existing gym data is upgraded in place and nothing is lost.

- `PRAGMA user_version` stores the schema version: a v1 database is version 0, and this migration takes it to version 1.
- `Database.init` runs `schema.sql` (the v1 tables), then each migration whose number is above `user_version`.
  Each migration runs in a transaction and bumps `user_version`.
- **Before migrating**, the app makes a backup copy of `gym.db`, using the feature F mechanism.

Migration 1 (v2):
```sql
ALTER TABLE subscription ADD COLUMN discount REAL NOT NULL DEFAULT 0;
ALTER TABLE member ADD COLUMN last_reminded_at TEXT;

CREATE TABLE expense (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    spent_on TEXT NOT NULL,
    category TEXT NOT NULL,
    amount   REAL NOT NULL CHECK (amount > 0),
    note     TEXT
);
CREATE INDEX idx_expense_date ON expense(spent_on);

CREATE TABLE setting (            -- language, theme, backup_dir, last_backup_at, country_code
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);
```

---

## 4. Code changes (by layer)

| Layer | New | Changed |
|---|---|---|
| model | `Expense` | `Subscription` (+discount), `MemberStatus` labels via I18n |
| dao | `ExpenseDao`, `SettingDao`, migrations in `Database` | `SubscriptionDao` (discount), `MemberDao` (reminded), `StatsDao` (expenses per month) |
| controller | `ExpensesController`, `ExpenseFormController`, `PlanFormController`, `RemindersController` | Plans (cards), Subscribe (discount), Members (print card), Check-in (codes, duplicate warning), Dashboard (profit), Settings (language, theme, backup), all screens (I18n) |
| util | `I18n`, `Theme`, `BackupService`, `MemberCard` (QR print), `WhatsApp` (link + phone format) | `Dialogs`/`App` (load FXML with bundle + theme) |
| resources | `messages_en/fr.properties`, `dark.css`, `plan-form`, `expenses`, `expense-form`, `reminders` FXML | every FXML (text keys), `style.css` (color variables) |
| build | ZXing core dependency | `package.ps1` copies every non-JavaFX library (not just SQLite) |

---

## 5. Build order (milestones)

The foundations come first, so every new screen is built translated and themed from day one.

| # | Milestone | Done when |
|---|---|---|
| 13 | **Migrations + settings table** | A v1 `gym.db` opens in v2 with data intact, `user_version` = 1, and a pre-migration backup exists. Tested on a v1-shaped database. |
| 14 | **FR / EN** on all existing screens | Switching the language in Settings changes every screen, dialog, status, receipt and CSV header. |
| 15 | **Dark / light mode** | The toggle in Settings works, every screen is readable in both themes, and no inline colors are left. |
| 16 | **Plans as cards** | Plans show as cards; add, edit and delete work, with the same rules as v1. |
| 17 | **Discounts** | Subscribing with a discount saves the right price, the balance is correct, and Details shows the discount. |
| 18 | **Expenses + profit** | The Expenses screen works, the dashboard shows profit, and the chart shows revenue vs expenses. |
| 19 | **Member cards + scanner check-in** | A printed card's QR code scanned into Check-in checks the member in; a second scan the same day asks first. |
| 20 | **WhatsApp reminders** | The list is right, the button opens WhatsApp with the correct number and message, and "reminded" is tracked. |
| 21 | **Automatic backups** | A daily backup is created, 14 are kept, the folder can be changed, and Backup now works. |
| 22 | **Release v2.0** | README/ARCHITECTURE updated, `package.ps1` builds v2.0, and the packaged app upgrades a v1 database correctly. |

Each milestone gets tests for its logic (migrations, discount math, phone formatting, member code parsing,
backup rotation, profit per month), a manual check in the app, then a commit.

---

## 6. Not in v2 (on purpose)

- **Receptionist account:** not chosen.
- **Pausing subscriptions:** not chosen.
- **Automatic SMS or email sending:** WhatsApp click was chosen instead; no paid provider.
- **Webcam QR scanning:** a USB scanner was chosen instead.
- **One-click restore from backup in the app:** restore stays a manual file copy, to avoid overwriting data by mistake.

## 7. Risks

- **FR / EN touches every screen.** It's the biggest milestone, and it's done early so later screens don't need redoing.
- **Migrations change real gym data.** That's why there's always a backup before migrating, and a test on a v1-shaped database.
- **WhatsApp links need WhatsApp** (Desktop or Web) on the gym PC, and members' numbers must be WhatsApp numbers.
- **The USB scanner's keyboard layout must match Windows' layout.** A FR/AZERTY mismatch can turn `M000123` into wrong characters. Test with the real scanner early in milestone 19.
