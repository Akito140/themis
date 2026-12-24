# Themis

Themis is an offline case tracker for a lawyer who works alone. It keeps clients, cases and court hearings
in one place on the lawyer's own computer. Lawyers must keep client information secret, so names, phone
numbers and case notes are encrypted. If the laptop is lost, nobody can read them without the password.

Capstone project for the course Java Programming Language, E|C LA, Fall 2026.

- **User guide:** [docs/USER_GUIDE.md](docs/USER_GUIDE.md) ([PDF](docs/USER_GUIDE.pdf))
- **Screencast:** _link will be added here_
- **AI use log:** [AI_LOG.md](AI_LOG.md)

## Screenshots

| Login | Cases |
|---|---|
| ![Login screen](docs/img/login.png) | ![Cases screen](docs/img/cases.png) |
| **Hearings** | **Report** |
| ![Hearings screen](docs/img/hearings.png) | ![Report screen](docs/img/report.png) |

## Features

- **Account and login.** The first run asks for a username and a password of at least 8 characters. A mistake
  at login always gives the same message, so it does not show which part was wrong. After 5 wrong passwords
  in a row, login is blocked for 30 seconds. The middle column on the login screen loses one drum with every
  failed attempt.
- **Cases.** Add, edit and delete cases, search by case number or client, filter by stage. The selected case
  is shown as a column: its four drums are the stages Filed, Preparation, In court and Decided.
- **Clients.** Names and phone numbers. A client who has cases cannot be deleted.
- **Hearings.** Upcoming, past or all. Two hearings at the same date and time are refused.
- **Report.** Hearings in the next 7 days, number of cases by stage, top 5 clients by number of cases.
- **Backup and restore.** One file, chosen by the user. Encrypted data stays encrypted in the backup.
- **Offline.** Themis does not use the network. There is no server and no cloud.

Built with Java 25, JavaFX 25 (FXML), SQLite through JDBC and Maven. Password hashing and encryption use only
the JDK (`javax.crypto`).

## Install

Download `Themis-1.0.0.exe` from the Releases page of this repository and run it. Java is not needed.
The [user guide](docs/USER_GUIDE.md#1-install-themis) explains every step, including the Windows warning about
an unknown publisher.

## Build from source

You need Windows 10 or 11 and [JDK 25](https://adoptium.net/). Maven is not needed: the wrapper `mvnw.cmd`
downloads the right version on the first run.

Run the tests:

```powershell
.\mvnw.cmd test
```

Start the app:

```powershell
.\mvnw.cmd javafx:run
```

To try the app without touching your own data, give it another data folder:

```powershell
$env:JAVA_TOOL_OPTIONS = '-Dthemis.data=C:\temp\themis-test'
.\mvnw.cmd javafx:run
```

## Build the installer

You need the JDK from the step above and WiX Toolset 3.14. `jpackage` uses WiX to make `.exe` files. The archive
`wix314-binaries.zip` from the [WiX releases page](https://github.com/wixtoolset/wix3/releases) is enough:
unpack it into any folder.

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-installer.ps1 -WixPath C:\path\to\wix314
```

The result is `dist\Themis-1.0.0.exe`. The script runs the tests, builds the jar, collects the libraries in
`target\libs` and calls `jpackage`, which adds a Java runtime. It stops at the first step that fails.

- Without `-WixPath` the script uses the `WIX_HOME` variable, and then the folder `..\tools\wix314`.
  It does not change the system `PATH`.
- `-Type app-image` builds the program folder `dist\Themis` without an installer. This does not need WiX and
  is a quick way to check the packaged app.
- The version number comes from `pom.xml`. The upgrade code in the script stays the same for all versions,
  so a newer installer replaces the older program. To release a new version, change the version in `pom.xml`.
- An installer rebuilt with the same version number does not count as newer, and Windows may refuse to install it over
  the existing copy. Uninstall the old copy first. The data stays.

### Why the installer is per user

`jpackage` can install a program for the whole computer or for one Windows user. Themis is installed for one
user (`--win-per-user-install`):

- It needs no administrator rights, so it also works on a computer managed by an office or a college.
- Themis has one account, and its data lives in the home folder of one Windows user. A copy for every user of
  the computer would add nothing.

The price is that every Windows user who needs Themis installs it separately, and that the program folder is
not protected by administrator rights. Themis never writes to the program folder, only to the data folder.

## Where the data lives

`C:\Users\<name>\.themis\themis.db`, created on the first run. It is one SQLite file. Removing the program
does not delete it.

## Table design

```mermaid
erDiagram
    client ||--o{ legal_case : has
    legal_case ||--o{ hearing : has
```

**user**: the account. Themis has one account per installation.

| Column | Type | Notes |
|---|---|---|
| id | INTEGER | primary key |
| username | TEXT | unique |
| password_hash | TEXT | `salt:hash`, PBKDF2 with HMAC-SHA256, 600,000 iterations |
| key_salt | TEXT | second random salt, used to make the encryption key |

**client**

| Column | Type | Notes |
|---|---|---|
| id | INTEGER | primary key |
| full_name | TEXT | **encrypted** |
| phone | TEXT | **encrypted** |

**legal_case**

| Column | Type | Notes |
|---|---|---|
| id | INTEGER | primary key |
| client_id | INTEGER | foreign key to `client`, `ON DELETE RESTRICT`: a client with cases cannot be deleted |
| case_number | TEXT | unique, not encrypted |
| category | TEXT | CIVIL, FAMILY, LABOUR, CRIMINAL or ADMINISTRATIVE |
| stage | TEXT | FILED, PREPARATION, IN_COURT or DECIDED |
| opened_on | TEXT | date as YYYY-MM-DD |
| notes | TEXT | **encrypted** |

**hearing**

| Column | Type | Notes |
|---|---|---|
| id | INTEGER | primary key |
| case_id | INTEGER | foreign key to `legal_case`, `ON DELETE CASCADE`: hearings are deleted with their case |
| hearing_date | TEXT | date as YYYY-MM-DD |
| hearing_time | TEXT | time as HH:MM, 24 hours |
| court | TEXT | |
| room | TEXT | may be empty |

The pair `hearing_date` and `hearing_time` is unique: a lawyer cannot be in two courts at once.

### What is encrypted and why

Encrypted columns say who the client is, how to reach them and what the lawyer thinks about the case.
Each value is encrypted with AES-256 in GCM mode and gets its own random IV. The key is made from the password
at login, stays only in memory and is dropped at logout. It is never written to disk.

The case number is not encrypted, for two reasons:

- It must be unique, and the database checks this. With a random IV the same number gives a different text
  every time, so the database could not see that two numbers are equal.
- The number alone does not say who the client is or what the case is about.

Dates, stages, categories, courts and rooms are not encrypted either: the app sorts, filters and counts by
some of them in SQL. Someone who opens the file can see that a hearing takes place, but not for whom.

Client names are encrypted, so SQL cannot search or sort them. The app does this in Java after decryption.

## Project structure

```
src/main/java/kg/ecla/themis/
  App.java, Launcher.java    start-up and switching between screens (the installer starts Launcher)
  Session.java               what exists only while the user is logged in: the key and the DAOs
  controller/                one controller for each FXML screen and form, dialogs
  columns/                   the drawings: login columns, case column, stage chart, logo
  model/                     plain classes: User, Client, LegalCase, Hearing, enums
  db/                        Database (connection, tables, backup, restore) and the DAO classes with all SQL
  security/                  PasswordUtil (hashing), Crypto (AES-GCM), LoginGuard (lockout)
src/main/resources/          app.ico, FXML files, theme.css, fonts
src/test/java/               unit tests
scripts/build-installer.ps1  builds the installer
docs/                        user guide, screenshots, notes for the defense and the screencast (in Russian)
```

SQL is only in the `db` package, and every value goes into SQL through a `?` placeholder. Encryption and
decryption also happen there, so the rest of the app works with plain values.

## Credits

- Font: [Geologica](https://github.com/monokromskriftforlag/geologisk), SIL Open Font License 1.1. The license text is in
  [OFL.txt](src/main/resources/kg/ecla/themis/fonts/OFL.txt).
- The drawing of the columns is ported from the author's team web project, where a teammate first committed it.
- Libraries: [OpenJFX](https://openjfx.io/), [SQLite JDBC](https://github.com/xerial/sqlite-jdbc),
  [JUnit](https://junit.org/).
- An AI assistant helped to write the code and the documents. [AI_LOG.md](AI_LOG.md) says how it was used
  and how its work was checked. Reference: Anthropic. (2026). *Claude Code* (Claude Opus 5.6)
  [Large language model]. https://claude.com/claude-code
