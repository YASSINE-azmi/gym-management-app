# Gym Management App — v2.0

Desktop application to manage a gym: members, membership plans, subscriptions, payments, check-ins,
expenses and reminders. Built for **one administrator** on **one Windows PC**. Interface in **French or English**,
**light or dark** theme.

Java 25 · JavaFX 25 · SQLite · Maven · ZXing (QR codes). See [ARCHITECTURE.md](ARCHITECTURE.md) for the design
and [V2_PLAN.md](V2_PLAN.md) for what v2 added.

---

## Features

| Screen | What you can do |
|---|---|
| **Login** | First launch: create the admin password. Then: log in with it. |
| **Dashboard** | Active members, revenue and **profit** this month, subscriptions expiring within 7 days, today's check-ins; **revenue vs expenses** per month (last 12 months); active members per plan; members expiring soon. Shows a red warning if today's automatic backup failed. |
| **Members** | Add, edit, delete, search by name, phone or **member code**. Colored status (Active, Expiring soon, Expired, No subscription). **Subscribe / Renew** (with optional **discount**: amount or %), **Add payment**, **Details** (subscriptions, payments, visits), **Print card** (name, code, QR code), **Export CSV** (opens in Excel). |
| **Check-in** | Type a name/phone **or scan a member card** (USB scanner), press Enter. Asks before checking in a member without an active subscription, or a member already checked in today. View the check-ins of any day. |
| **Reminders** | Members whose subscription ends within 7 days or ended in the last 7 days, and members who owe money. **Send on WhatsApp** opens WhatsApp with the message already written (in the app's language); you press Send. Shows when each member was last reminded. |
| **Plans** | Plans as cards: name, price, duration, members on it. Add, edit, delete. |
| **Payments** | All payments in a date range with the total. **Print receipt** (choose "Microsoft Print to PDF" to save it as a PDF). |
| **Expenses** | Rent, salaries, equipment, utilities, other: add, edit, delete, total over a date range. |
| **Settings** | Language (Français / English), theme (light / dark), WhatsApp country code, **automatic backups** (folder, back up now), change the admin password, where the data file is. |

### Business rules

- A subscription's end date is its **last valid day**: a 30-day plan starting Dec 1 ends Dec 30.
- **Renew** starts the day after the current subscription ends, or today if it has already expired.
- **Discount**: "50" is an amount, "10%" a percentage of the plan price. The member owes the price after discount.
- **Expiring soon** = ends within the next 7 days. **Expired** = end date is in the past.
- **Balance due** = what the member's subscriptions cost minus everything they paid.
  New payments go to the oldest unpaid subscription first.
- **Profit** = payments received minus expenses, for the month.
- A plan used by a subscription cannot be deleted. Deleting a member also deletes their subscriptions, payments and visits.

---

## Requirements

- Windows 10 / 11
- **To run from the source code:** Java 25 (JDK). Check with `java -version`.
  Internet on the first build only (Maven downloads itself and the libraries). No database server.
- **To run the packaged app (`GymManagement.exe`):** nothing — Java is included.
- **Optional:** a USB barcode/QR scanner for check-in; WhatsApp Desktop or WhatsApp Web for reminders.

## Run

From the project folder:

```powershell
.\mvnw.cmd javafx:run
```

On first launch, create the admin password (at least 6 characters).

## Run the tests

```powershell
.\mvnw.cmd test
```

58 tests, including one that opens every screen, dialog, the receipt and the member card in both languages
and fails if any text is cut off with "…".

---

## Build the Windows app (for the gym PC)

```powershell
powershell -ExecutionPolicy Bypass -File scripts\package.ps1
```

This runs the tests, then creates:

- `target\dist\GymManagement\GymManagement.exe`: the app, with its own Java inside (about 105 MB)
- `target\dist\GymManagement-2.0.zip`: the same folder zipped (about 42 MB)

On the gym PC: unzip anywhere (for example `C:\GymManagement`), then double-click `GymManagement.exe`.
Nothing else needs to be installed. Create a desktop shortcut to the exe for convenience.

**Upgrading from v1:** replace the app folder with the v2 one and start it. The data is upgraded automatically
on first start (a copy of the v1 data is saved first in the `backups` folder, as `gym-before-v1-….db`).

---

## Data and backup

- All data is stored in one SQLite file: **`%APPDATA%\GymManagement\gym.db`**
  (for example `C:\Users\<you>\AppData\Roaming\GymManagement\gym.db`). The exact path is shown in **Settings**.
- Updating the app (replacing the app folder) keeps the data, because the data is not inside the app folder.
- **Automatic backups:** every day, the first time the app opens, a copy is saved in the backup folder
  (default `%APPDATA%\GymManagement\backups`; choose a USB key or OneDrive folder in **Settings** so a copy
  survives if the PC breaks). The last 14 daily copies are kept. **Back up now** is in Settings too.
  If a backup fails (USB key unplugged…), the app still starts and the Dashboard shows a red warning.
- **Restore:** close the app, put the old `gym.db` aside, copy the backup file into `%APPDATA%\GymManagement\`
  and rename it `gym.db`. Restore is manual on purpose, so data is never overwritten by mistake.
- **Forgot the password?** There is no recovery. Back up `gym.db` first; deleting it resets the app
  (new password) but also erases **all** gym data.
- Member data is never pushed to GitHub (`gym.db` is in `.gitignore` and lives outside the project).

---

## Member cards and scanners

- Every member has a code: `M` + their number on 6 digits (e.g. `M000123`), printed with a QR code by **Print card**.
- Any USB scanner that "types like a keyboard" works: it types the code and Enter into the Check-in search box.
- If the scanner is set to a US keyboard and Windows to French (AZERTY), the code arrives as `?ààà&é"`;
  the app recognises it anyway.

---

## Project structure

```
src/main/java/com/gym/
  App.java          entry point: data file, database init/upgrade, daily backup, language, theme, login
  model/            data classes (Member, Plan, Subscription, Payment, Expense, ...)
  dao/              all SQL (JDBC + SQLite); Database.java holds the schema upgrades (migrations)
  controller/       one controller per screen / dialog
  util/             rules and helpers: SubscriptionRules, I18n, Theme, BackupService, MemberCode, QrCode,
                    WhatsApp, Reminders, Printing (receipts, cards), CsvExporter, PasswordHasher, Dialogs, Forms
src/main/resources/com/gym/
  view/*.fxml       screens and dialogs
  messages_en.properties / messages_fr.properties   every visible text, in both languages
  style.css / dark.css                             light theme (all colors as variables) / dark overrides
  schema.sql        v1 tables (later changes are migrations in Database.java)
src/test/java/      JUnit tests
scripts/package.ps1 builds the Windows app (jlink + jpackage)
```
