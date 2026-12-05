# Gym Management App

Desktop application to manage a gym: members, membership plans, subscriptions, payments and check-ins.
Built for **one administrator** on **one Windows PC**.

Java 25 · JavaFX 25 · SQLite · Maven. See [ARCHITECTURE.md](ARCHITECTURE.md) for the design.

---

## Features

| Screen | What you can do |
|---|---|
| **Login** | First launch: create the admin password. Then: log in with it. |
| **Dashboard** | Active members, revenue this month, subscriptions expiring within 7 days, today's check-ins, revenue per month chart (last 12 months), active members per plan, list of members expiring soon. |
| **Members** | Add, edit, delete, search by name or phone. Status shown in color: Active, Expiring soon, Expired, No subscription. **Subscribe / Renew**, **Add payment**, **Details** (subscriptions, payments and visits history), **Export CSV** (opens in Excel). |
| **Check-in** | Type a name or phone, press Enter. Asks before checking in a member without an active subscription. View the check-ins of any day. |
| **Plans** | Create membership plans: name, duration in days, price. |
| **Payments** | All payments in a date range with the total. **Print receipt** (choose "Microsoft Print to PDF" to save it as a PDF). |
| **Settings** | Change the admin password. |

### Business rules

- A subscription's end date is its **last valid day**: a 30-day plan starting Dec 1 ends Dec 30.
- **Renew** starts the day after the current subscription ends, or today if it has already expired.
- **Expiring soon** = ends within the next 7 days. **Expired** = end date is in the past.
- **Balance due** = price of all the member's subscriptions minus everything they paid.
  New payments go to the oldest unpaid subscription first.
- A plan used by a subscription cannot be deleted. Deleting a member also deletes their subscriptions, payments and visits.

---

## Requirements

- Windows 10 / 11
- **Java 25** (JDK). Check with `java -version`.
- Internet on the first build only (Maven downloads itself and the libraries). Nothing else to install: no database server.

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

---

## Build the Windows app (for the gym PC)

```powershell
powershell -ExecutionPolicy Bypass -File scripts\package.ps1
```

This runs the tests, then creates:

- `target\dist\GymManagement\GymManagement.exe`: the app, with its own Java inside
- `target\dist\GymManagement-1.0.zip`: the same folder zipped (about 85 MB)

On the gym PC: unzip anywhere (for example `C:\GymManagement`), then double-click `GymManagement.exe`.
Nothing else needs to be installed. Create a desktop shortcut to the exe for convenience.

---

## Data and backup

- All data is stored in one SQLite file: **`%APPDATA%\GymManagement\gym.db`**
  (for example `C:\Users\<you>\AppData\Roaming\GymManagement\gym.db`).
  The exact path is shown on the **Settings** screen.
- Updating the app (replacing the app folder) keeps the data, because the data is not inside the app folder.
- **Backup:** close the app and copy `gym.db` somewhere safe (USB key, cloud folder).
  To restore, close the app and put the copy back in that folder.
- **Forgot the password?** There is no recovery. Back up `gym.db` first; deleting it resets the app
  (new password) but also erases **all** gym data.
- Member data is never pushed to GitHub (`gym.db` is in `.gitignore` and lives outside the project).

---
## Project structure

```
src/main/java/com/gym/
  App.java          entry point: database init, login, main window
  model/            data classes (Member, Plan, Subscription, Payment, ...)
  dao/              all SQL (JDBC + SQLite)
  controller/       one controller per screen / dialog
  util/             password hashing, date rules, CSV, receipts, dialogs
src/main/resources/com/gym/
  view/*.fxml       screens and dialogs
  style.css         application styles
  schema.sql        database tables
src/test/java/      JUnit tests
```
