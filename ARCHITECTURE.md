# Gym Management App — Architecture

> Sections 1–12 describe v1 and are still accurate. **Section 13 lists everything v2.0 added or changed.**

Desktop application for managing a gym's members, subscriptions, payments and attendance.
Used by **one administrator** on **one Windows PC**.

---

## 1. Goals and constraints

| Item | Decision |
|---|---|
| Users | One admin, protected by a single password |
| Platform | Windows desktop (runs anywhere Java 25 runs) |
| Language | Java 25 |
| UI | JavaFX 25 with FXML views and one CSS stylesheet |
| Database | SQLite (one file `gym.db`, no server to install) |
| Build | Maven via the Maven Wrapper (`mvnw`) — no Maven install needed |
| Architecture | MVC + DAO |
| External libraries | JavaFX, `sqlite-jdbc` (and JUnit 5 for tests) — nothing else |

---

## 2. Features (v1)

1. **Login** — first launch: admin creates a password. Later launches: password required. Password can be changed in Settings.
2. **Members** — add / edit / delete / search (name, phone). Status shown: *Active*, *Expiring soon* (≤ 7 days), *Expired*.
3. **Plans** — CRUD of membership plans: name, duration (days), price.
4. **Subscriptions** — assign a plan to a member; `end_date = start_date + duration − 1` (last valid day, inclusive). Renew starts the day after the current end date, or today if already expired. Full history kept.
5. **Payments** — amount, date, method (Cash / Card), linked to a subscription. Shows paid and remaining amounts.
6. **Attendance** — search member → "Check in". Warns if subscription expired. Visit history per member.
7. **Dashboard** — active members, revenue this month, expiring this week, today's check-ins; revenue-per-month bar chart; members-per-plan pie chart; list of members expiring soon.
8. **Receipts & export** — print a payment receipt (Windows "Microsoft Print to PDF" saves it as PDF); export members table to CSV (opens in Excel).

**Out of scope for v1:** multiple users/roles, member photos, SMS/email reminders, trainers/classes, cloud database, `.xlsx` export, translations.

---

## 3. Layered architecture

```
┌──────────────────────────────────────────────┐
│  VIEW        FXML files + style.css          │  what the admin sees
├──────────────────────────────────────────────┤
│  CONTROLLER  *Controller.java                │  handles clicks, validates input,
│                                              │  fills tables/charts
├──────────────────────────────────────────────┤
│  DAO         *Dao.java                       │  all SQL lives here (JDBC)
├──────────────────────────────────────────────┤
│  MODEL       Member, Plan, Subscription ...  │  plain data classes
├──────────────────────────────────────────────┤
│  DATABASE    gym.db (SQLite)                 │
└──────────────────────────────────────────────┘
```

Rules:
- **Views** contain no logic — only layout (FXML) and style (CSS).
- **Controllers** never write SQL; they call DAOs.
- **DAOs** never touch JavaFX; they take and return model objects.
- **Models** are plain Java classes with no dependencies.
- Small reusable logic (password hashing, CSV, printing, date rules) goes in `util/`.

---

## 4. Project structure

```
gym-management-app/
├── ARCHITECTURE.md
├── README.md
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/            # Maven Wrapper
├── .gitignore                       # target/, *.class, gym.db, .idea/
└── src/
    ├── main/
    │   ├── java/
    │   │   ├── module-info.java
    │   │   └── com/gym/
    │   │       ├── App.java                     # JavaFX entry point, opens Login
    │   │       ├── model/
    │   │       │   ├── Member.java
    │   │       │   ├── Plan.java
    │   │       │   ├── Subscription.java
    │   │       │   ├── Payment.java
    │   │       │   ├── Attendance.java
    │   │       │   └── MemberStatus.java        # enum ACTIVE, EXPIRING_SOON, EXPIRED, NONE
    │   │       ├── dao/
    │   │       │   ├── Database.java            # connection + runs schema.sql on first start
    │   │       │   ├── AdminDao.java
    │   │       │   ├── MemberDao.java
    │   │       │   ├── PlanDao.java
    │   │       │   ├── SubscriptionDao.java
    │   │       │   ├── PaymentDao.java
    │   │       │   ├── AttendanceDao.java
    │   │       │   └── StatsDao.java            # dashboard aggregate queries
    │   │       ├── controller/
    │   │       │   ├── LoginController.java
    │   │       │   ├── MainController.java      # sidebar navigation, swaps center view
    │   │       │   ├── DashboardController.java
    │   │       │   ├── MembersController.java
    │   │       │   ├── MemberFormController.java
    │   │       │   ├── MemberDetailsController.java  # subscriptions, payments, visits of one member
    │   │       │   ├── SubscribeController.java      # new / renew subscription + first payment
    │   │       │   ├── PlansController.java
    │   │       │   ├── CheckInController.java
    │   │       │   ├── PaymentsController.java
    │   │       │   └── SettingsController.java       # change password
    │   │       └── util/
    │   │           ├── PasswordHasher.java      # PBKDF2 + salt (javax.crypto)
    │   │           ├── SubscriptionRules.java   # end date, renew date, member status
    │   │           ├── CsvExporter.java
    │   │           ├── ReceiptPrinter.java      # JavaFX PrinterJob
    │   │           └── Alerts.java              # error / confirm dialogs
    │   └── resources/com/gym/
    │       ├── schema.sql
    │       ├── style.css
    │       └── view/
    │           ├── login.fxml
    │           ├── main.fxml
    │           ├── dashboard.fxml
    │           ├── members.fxml
    │           ├── member-form.fxml
    │           ├── member-details.fxml
    │           ├── subscribe.fxml
    │           ├── plans.fxml
    │           ├── checkin.fxml
    │           ├── payments.fxml
    │           └── settings.fxml
    └── test/java/com/gym/
        ├── util/PasswordHasherTest.java
        ├── util/SubscriptionRulesTest.java
        └── dao/MemberDaoTest.java       # runs against an in-memory SQLite DB
```

---

## 5. Database

File: `%APPDATA%\GymManagement\gym.db` (path in `App.DATA_FILE`), created on first launch, so the app finds its data wherever it is started from. Schema in `src/main/resources/com/gym/schema.sql`.
Dates are stored as ISO text (`YYYY-MM-DD`, `YYYY-MM-DDTHH:MM:SS`), which SQLite compares and sorts correctly.

```sql
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS admin (
    id            INTEGER PRIMARY KEY CHECK (id = 1),   -- only one admin row
    password_hash TEXT NOT NULL,
    salt          TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS member (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    first_name  TEXT NOT NULL,
    last_name   TEXT NOT NULL,
    phone       TEXT NOT NULL UNIQUE,
    email       TEXT,
    birth_date  TEXT,
    gender      TEXT CHECK (gender IN ('M','F')),
    join_date   TEXT NOT NULL,
    notes       TEXT
);

CREATE TABLE IF NOT EXISTS plan (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    name          TEXT NOT NULL UNIQUE,
    duration_days INTEGER NOT NULL CHECK (duration_days > 0),
    price         REAL NOT NULL CHECK (price >= 0)
);

CREATE TABLE IF NOT EXISTS subscription (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id   INTEGER NOT NULL REFERENCES member(id) ON DELETE CASCADE,
    plan_id     INTEGER NOT NULL REFERENCES plan(id),
    start_date  TEXT NOT NULL,
    end_date    TEXT NOT NULL,
    price       REAL NOT NULL          -- copied from plan at subscription time
);

CREATE TABLE IF NOT EXISTS payment (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    subscription_id INTEGER NOT NULL REFERENCES subscription(id) ON DELETE CASCADE,
    amount          REAL NOT NULL CHECK (amount > 0),
    paid_at         TEXT NOT NULL,
    method          TEXT NOT NULL CHECK (method IN ('CASH','CARD'))
);

CREATE TABLE IF NOT EXISTS attendance (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id      INTEGER NOT NULL REFERENCES member(id) ON DELETE CASCADE,
    checked_in_at  TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sub_member  ON subscription(member_id);
CREATE INDEX IF NOT EXISTS idx_pay_sub     ON payment(subscription_id);
CREATE INDEX IF NOT EXISTS idx_att_member  ON attendance(member_id);
```

### Entity relationships

```
member 1 ──── * subscription * ──── 1 plan
member 1 ──── * attendance
subscription 1 ──── * payment
```

Notes:
- `subscription.price` is copied from the plan so changing a plan's price later does not rewrite history.
- A plan used by subscriptions cannot be deleted (foreign key); the UI shows a message instead.
- Member status is **computed**, never stored: from the latest `end_date` (see §7).
- `PRAGMA foreign_keys = ON` must be run on every new connection (done in `Database.java`).

---

## 6. Screens and navigation

```
Login ──(ok)──► Main window
                 ├── Sidebar: Dashboard | Members | Check-in | Plans | Payments | Settings | Logout
                 └── Center: the selected screen

Members ──► Add/Edit member (dialog)
        ──► Member details ──► New subscription / Renew (dialog, includes first payment)
                           ──► Add payment (dialog)
                           ──► Print receipt
        ──► Export CSV
```

| Screen | Content |
|---|---|
| Login | Password field (first launch: create + confirm) |
| Dashboard | 4 stat cards, revenue bar chart (last 12 months), members-per-plan pie chart, "expiring soon" table |
| Members | Search box, table (name, phone, plan, end date, status), Add / Edit / Delete / Details / Export CSV |
| Member details | Info, subscriptions history, payments history (with paid / remaining), visits history |
| Check-in | Search box, matching members, "Check in" button, today's check-ins list |
| Plans | Table + form (name, duration, price) |
| Payments | All payments, filter by date range, total, print receipt |
| Settings | Change password |

`MainController` loads each screen's FXML into the center of a `BorderPane`.

---

## 7. Business rules (`util/SubscriptionRules`)

| Rule | Definition |
|---|---|
| End date | `start_date + plan.duration_days − 1` (inclusive: 30-day plan from Dec 1 ends Dec 30) |
| Renew start | if latest `end_date` ≥ today → `end_date + 1 day`; else → today |
| Status ACTIVE | latest `end_date` ≥ today + 8 days |
| Status EXPIRING_SOON | today ≤ latest `end_date` ≤ today + 7 days |
| Status EXPIRED | latest `end_date` < today |
| Status NONE | member never subscribed |
| Remaining to pay | `subscription.price − SUM(payment.amount)`; new payments go to the oldest unpaid subscription |
| Check-in allowed | always recorded; shows a warning if status is EXPIRED or NONE |

These rules are pure functions (dates in, result out), so they are unit-tested.

---

## 8. Main flows

**Startup**
1. `App` → `Database.init()` creates `gym.db` and runs `schema.sql` if needed.
2. `AdminDao.exists()` ? show login : show "create password".
3. On success → `main.fxml` with Dashboard.

**New member + subscription**
1. Members → Add → `MemberFormController` validates → `MemberDao.insert`.
2. Details → Subscribe → choose plan, start date (default today), first payment amount/method.
3. `SubscribeController` computes end date (`SubscriptionRules`), then in **one transaction**: `SubscriptionDao.insert` + `PaymentDao.insert`.
4. Optional: print receipt.

**Check-in**
1. Type name/phone → list filters live.
2. Click member → status shown → "Check in" → `AttendanceDao.insert(now)`.

---

## 9. Security and data safety

- Password stored as PBKDF2-HMAC-SHA256 hash + random salt (never plain text).
- All SQL uses `PreparedStatement` (no string concatenation → no SQL injection).
- Input validated in controllers before saving (required fields, phone format, positive amounts, valid dates).
- Delete actions ask for confirmation; deleting a member also deletes their subscriptions, payments and visits (cascade) — the confirm dialog says so.
- Multi-step saves (subscription + payment) run inside a transaction.
- **Backup** = copy `gym.db` (its path is shown on the Settings screen).

---

## 10. Build and run

```powershell
.\mvnw.cmd javafx:run        # run the app
.\mvnw.cmd test              # run unit tests
.\mvnw.cmd clean package     # build
```

Key `pom.xml` parts:
- `org.openjfx:javafx-controls` and `javafx-fxml` (version 25)
- `org.xerial:sqlite-jdbc`
- `org.junit.jupiter:junit-jupiter` (test scope)
- `org.openjfx:javafx-maven-plugin` with `mainClass = com.gym/com.gym.App`
- `maven-compiler-plugin` with `release 25`

`scripts\package.ps1` builds a self-contained app with `jlink` (Java + JavaFX runtime) and `jpackage` (`GymManagement.exe` + zip), so the gym PC needs nothing installed. A setup `.exe`/`.msi` would additionally need the WiX Toolset.

---

## 11. Build order (milestones)

| # | Milestone | Done when |
|---|---|---|
| 1 | Maven project, wrapper, `module-info`, empty window, `Database` + `schema.sql` | `mvnw javafx:run` opens a window and `gym.db` appears with all tables |
| 2 | Login + `PasswordHasher` (+ tests) | Create password, restart, log in; wrong password refused |
| 3 | Main window + sidebar navigation | Each sidebar button swaps the center screen |
| 4 | Plans CRUD | Add / edit / delete plans |
| 5 | Members CRUD + search + status | Members table works, status column correct |
| 6 | Subscriptions + payments + `SubscriptionRules` (+ tests) | Subscribe, renew, pay; remaining amount correct |
| 7 | Member details screen | Shows subscriptions, payments, visits |
| 8 | Check-in | Check-in recorded, warning on expired |
| 9 | Dashboard | Stats and charts match the data |
| 10 | Receipt printing + CSV export | PDF receipt saved; CSV opens in Excel |
| 11 | Styling, validation pass, README | App looks consistent; bad input shows clear errors |
| 12 | (Optional) `jpackage` installer | Installs and runs on a PC without Java |

Commit and push after each milestone.

---

## 12. Testing

- **Unit tests (JUnit 5):** `SubscriptionRules` (end date, renew start, all statuses, edge days), `PasswordHasher` (correct / wrong password, different salts).
- **DAO tests:** run against an in-memory SQLite database (`jdbc:sqlite::memory:`) with `schema.sql`.
- **Manual test checklist:** the "Done when" column of §11.

---

## 13. Version 2.0

v2 adds the features chosen in [V2_PLAN.md](V2_PLAN.md) (milestones 13–22), keeping the same layers
(View → Controller → DAO → Model, helpers in `util/`).

### 13.1 What was added

| Area | How it is built |
|---|---|
| **Database upgrades** | `Database.java` keeps a list of migrations; `PRAGMA user_version` stores the schema version (v1 = 0). At startup, pending migrations run in a transaction each, after a backup copy (`VACUUM INTO`) named `gym-before-vN-….db`. |
| **French / English** | `messages_en/fr.properties`; FXML uses `text="%key"`, code uses `I18n.t(key, args)`. Language saved in `setting`, applied by reloading the main window. Dialog buttons get their text from the bundle (JavaFX's built-in ones follow the Windows language). |
| **Dark / light theme** | Every color is a variable on `.root` in `style.css`; `dark.css` only overrides the variables. `Theme` applies them; no color is hard-coded in screens. |
| **Plans as cards** | `PlansController` builds one card per plan; add/edit in `plan-form` dialog; `PlanDao.activeMembersByPlan`. |
| **Discounts** | `subscription.discount`; `subscription.price` is what the member owes (after discount). `SubscriptionRules.discount` parses "50" or "10%". |
| **Expenses and profit** | `expense` table, `ExpenseDao`, Expenses screen; `StatsDao` computes revenue and expenses per month with one shared query. |
| **Member cards & scanner** | `MemberCode` (M + id, also decodes a US-layout scanner typing on AZERTY), `QrCode` (ZXing), `MemberCardPrinter`; search matches codes; `AttendanceDao.lastOn` warns before a second check-in the same day. |
| **WhatsApp reminders** | `Reminders` (who, why, which message), `WhatsApp` (international number, `wa.me` link); `App.openLink` opens it; `member.last_reminded_at`. Nothing is sent without the admin pressing Send. |
| **Automatic backups** | `BackupService`: daily copy at startup (24 h rule), keeps 14, folder chosen in Settings; failures never block startup and show on the Dashboard. |
| **Printing** | `Printing` lays out off-screen nodes at their natural size (otherwise every text printed as "…") and scales them to the paper; used by receipts and member cards. |

### 13.2 Database (migration 1)

```sql
ALTER TABLE subscription ADD COLUMN discount REAL NOT NULL DEFAULT 0;
ALTER TABLE member ADD COLUMN last_reminded_at TEXT;
CREATE TABLE expense (id INTEGER PRIMARY KEY AUTOINCREMENT, spent_on TEXT NOT NULL, category TEXT NOT NULL,
                      amount REAL NOT NULL CHECK (amount > 0), note TEXT);
CREATE INDEX idx_expense_date ON expense(spent_on);
CREATE TABLE setting (key TEXT PRIMARY KEY, value TEXT NOT NULL);   -- language, theme, country_code, backup_dir, last_backup_at
```

Data file: `%APPDATA%\GymManagement\gym.db` (fixed, see `App.DATA_FILE`), backups in `%APPDATA%\GymManagement\backups`
unless another folder is chosen.

### 13.3 Screens (sidebar)

Dashboard · Members · Check-in · **Reminders** · Plans · Payments · **Expenses** · Settings · Log out.
New dialogs: `plan-form`, `expense-form`. Every screen and dialog exists in both languages and both themes.

### 13.4 Testing

58 JUnit tests. Besides the rules and DAOs, v2 adds:

- **Upgrade test**: a database built exactly like v1 (with data) is upgraded with nothing lost, and backed up first.
- **I18nTest**: both languages have the same keys, and every key used in FXML or code exists.
- **ThemeTest**: `dark.css` overrides exactly the variables of `style.css`.
- **TextFitTest**: opens every screen, dialog, the receipt and the member card in both languages at the real window
  size and fails if any interface text is cut off with "…".
- **QrCodeTest**: the QR code on the card decodes back to the member code.

The packaged v2.0 app was also run on a copy of a real v1 database: version 0 → 1, all counts and the payment
total unchanged, pre-upgrade copy and first daily backup created.

### 13.5 Packaging

`scripts\package.ps1` (version set at the top): tests → `jlink` runtime with JavaFX → `jpackage` app image with the
app, SQLite and ZXing as modules → `GymManagement-2.0.zip`. A setup `.exe`/`.msi` would additionally need the WiX Toolset.