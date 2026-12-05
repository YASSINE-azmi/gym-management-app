CREATE TABLE IF NOT EXISTS admin (
    id            INTEGER PRIMARY KEY CHECK (id = 1),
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
    price       REAL NOT NULL
);

CREATE TABLE IF NOT EXISTS payment (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    subscription_id INTEGER NOT NULL REFERENCES subscription(id) ON DELETE CASCADE,
    amount          REAL NOT NULL CHECK (amount > 0),
    paid_at         TEXT NOT NULL,
    method          TEXT NOT NULL CHECK (method IN ('CASH','CARD'))
);

CREATE TABLE IF NOT EXISTS attendance (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id     INTEGER NOT NULL REFERENCES member(id) ON DELETE CASCADE,
    checked_in_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sub_member ON subscription(member_id);
CREATE INDEX IF NOT EXISTS idx_pay_sub    ON payment(subscription_id);
CREATE INDEX IF NOT EXISTS idx_att_member ON attendance(member_id);
