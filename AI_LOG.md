# AI Use Log

Tool for all entries unless noted: Claude Code (Claude Opus 5.6), Anthropic, 2026, https://claude.com/claude-code

## 2026-12-24, session 1: topic, plan and foundation

**Purpose.** Choose a topic, write the M1 proposal, build the base of the project.

**Prompts (translated from Russian, shortened).**
- "Open the Java course folder and read the project brief."
- "Another topic, not about games, something serious." Then: "Let's take Themis."
- "Take the design from the repository of my web project."
- "Let's split the work into 3-4 parallel sessions."

**What the AI made.** Maven project, model classes, DAO classes, PBKDF2 password hash, AES-GCM encryption,
login lockout, backup and restore, theme.css and 15 unit tests.

**What I decided.** The topic, the design, the deadline, the public repository and the split into sessions.

**How it was checked.** `mvnw test`: 15 tests. They look for plain text inside the .db file, try SQL inside a
client name, a wrong key, a changed encrypted value, and a wrong file in restore.

**What the AI got wrong.**
- It first suggested game topics; a Minecraft mod turned out not to fit the brief (no JavaFX, no own installer).
- It ran one command that read the Git e-mail and called a website in the same step. A privacy check stopped it.
  The e-mail was removed from the command, and commits use the GitHub no-reply address.

## 2026-12-24, parallel session: dotted columns, login and create account

**Purpose.** Draw the columns of the web project in JavaFX and build the two dark screens.

**Prompt (summary).** The task was written by the coordinating Claude session from my decisions: port the dotted
Ionic columns from my web project to a JavaFX renderer without WebGL; middle column with five drums, one per login
attempt; one column for the stage of a case and a chart of four columns for the report; login with a 30 second
lock after five wrong passwords; create account; check theme.css on tables, combo boxes, date pickers and dialogs.

**What the AI made.** The package `columns` (shape, camera, renderer, `HeroColumns`, `StageColumn`, `StageChart`,
`Logo`), `login.fxml`, `setup.fxml` with their controllers, new rules in `theme.css`, and 9 tests.

**What was kept.** Everything on this branch. The shape of the column is a port of `src/columns/shapes.js` from the
team web project, where a teammate first committed it; the credit is at the top of `ColumnShape.java`.

**How it was checked.**
- `LoginScreensTest` opens the real app with an empty data folder: field messages, create account, wrong password,
  wrong username, the Enter key, five failures, and the lock after the login screen is opened again.
- `ColumnsTest` checks the parts of a column, the camera and that a column hides the dots behind it.
- Pictures of both screens, all four drawings and a page with all controls were saved as PNG and looked at.
- In a real window at 125% scaling the login columns ran at 60 frames per second (740x780 and 1440x1000).

**What the AI got wrong.**
- Its first renderer test failed with "Not on FX application thread": the picture may be updated only on the JavaFX
  thread. The test now runs there.
- `StageColumn` would have kept its timer running for about a minute instead of 4 seconds when the stage was set
  before the window was open. Found while rereading the code; the rule is now in one place, `DotScene`.
- The chosen day in the calendar lost its colour, because the AI wrote `:selected` while JavaFX uses a style class
  `.selected` there. Seen in a picture and fixed.
- On white, the first version of the camera stood too close, and stray dots of the back side showed next to the
  capitals. The camera was moved far away.

## 2026-12-24, parallel session: Cases and Clients

**Purpose.** Build the Cases and Clients sections and their two forms.

**Prompt (summary).** The brief for this parallel session was written by the coordinator Claude session. It listed the
files this session may edit, the columns and buttons of both sections, the checks with their messages, what happens
after add, edit and delete, and the rule "short methods, no extra libraries, SQL only in DAO classes".

**What the AI made and what was kept.** `CasesController`, `ClientsController`, `CaseFormController`,
`ClientFormController`, four FXML files and three test classes. Everything in the commits of this session was kept.
Points to know for the defense:
- Client names are encrypted, so SQL cannot search them. The search runs in Java: `FilteredList` with one small rule,
  `matches`. A `SortedList` around it keeps sorting by header.
- Every check is a small static method that returns a message or null, so it is tested without a window.
- The DatePicker has its own text converter. The standard one silently puts the old date back after a wrong text.

**How it was checked.** 56 new tests, 71 together with the earlier ones, all pass: search rule, phone, name, number,
date and notes checks, and add, edit, delete, search and filter through the real forms with a temporary database.
Then the AI ran a script with real windows and dialogs (no clients yet, wrong date, double click, cancel, delete) and
looked at PNG pictures of both sections, both forms and the dialogs.

**What the AI got wrong.**
- The first layout cut off the dates at the smallest window size. Seen in a picture, fixed with minimum column widths.
- It guessed a height of 168 px for the column drawing before that class existed. The real one is tall and looked tiny.
  Now the column takes the free height and the notes scroll. This change then cut long case numbers in the panel to one
  line; seen in the next picture and fixed.
- Double click first edited the selected row, not the clicked one. With Ctrl held the selection can be empty, and
  "Edit client" would open an empty form. Found by reading the code again. The first try to fix it changed nothing,
  because the script needed Python, which is not installed. The output of the command showed that.
- Two tests failed at first: a DatePicker has no text until it is drawn once. The mistake was in the tests, not in the
  app. The tests now draw the form first.
- The message for a client with one case said "Delete the cases". Reworded.

## 2026-12-24, parallel session: main window, hearings and report

**Purpose.** Build the main window with navigation, backup, restore and logout, the Hearings section with its form,
and the Report section.

**Prompt (shortened).** "Build the main window of Themis with navigation, backup, restore and logout, and the
Hearings and Report sections." The prompt also listed the files this session may edit, the rules for a hearing
(not in the past, no two at the same time, length limits), the look, and what "done" means.

**What was kept.** `MainController`, `HearingsController`, `HearingFormController`, `ReportController`, their FXML
files, `main.css` and 21 tests.

**How it was checked.** `mvnw test`: 36 tests, 21 of them new. They start the real window with a temporary database,
press the real buttons, fill the hearing form with wrong values, and make a backup and restore it. The class
`MainShots` saves pictures of the screens into `target/shots`, and the pictures were looked at one by one.

**What the AI got wrong.**
- It named a style for the report rows `.cell`. JavaFX uses this name for all table cells, so the rows of the
  hearings table got gaps and double lines. It was seen in a picture and renamed to `.report-cell`.
- The first hearing form used the standard date converter. When a user edited a hearing, typed nonsense into the date
  and left the field, the old date came back, and Save accepted it without a message. Now nonsense empties the field,
  Save asks for a date, and there is a test for it.
- The scroll bar was made so thin that it could not be seen. It was seen in a picture and fixed.
- In a test helper it searched for buttons with two style classes separated by a comma, which JavaFX does not
  support, so no button was found. It first blamed the language of Windows, and a check of the settings showed that
  this was wrong.
- The keyboard test passed alone and once failed in the full run. It pressed a key before the first layout, when a
  JavaFX button does not react to keys yet. The cause was proved with a small experiment, and the test was fixed.

## 2026-12-24, parallel session: installer and documents

**Purpose.** Build the Windows installer, draw the app icon, write the README, the user guide, the defense notes and
the screencast script.

**Prompt (summary).** The coordinating session gave this one a written task: a PowerShell script that runs Maven and
`jpackage` and stops on every failed step, an icon of an Ionic column made of square dots, and four documents that
describe only behaviour that exists. Rules: edit only its own files, do not run the installer, do not touch the real
data folder, do not write personal data.

**What was kept.** `scripts/build-installer.ps1`, `src/main/resources/app.ico`, `README.md`, `docs/USER_GUIDE.md`,
`docs/DEFENSE.md`, `docs/SCREENCAST.md`. The installer is per user, because it then needs no administrator rights.

**How it was checked.**
- The script was run for the program folder and for the `.exe`, and also without WiX, to see the error message.
- The packaged `Themis.exe` was started with a temporary data folder. The window opened and `themis.db` appeared with
  its four tables.
- A small test class was run inside the packaged Java runtime: password hash, encryption, backup, delete, restore.
- The package inside the `.exe` was read without installing it: install folder, shortcuts, version, upgrade code.
- The start from source with a separate data folder, as written in the README, was run.
- Every class and method named in the defense notes was searched for in the code. Two of the three practice changes
  (search by category, 60 second lockout) were made on a copy of the project and run with the tests.
- The icon was looked at in all four sizes.

**What the AI got wrong.**
- **The installed app could not start.** The AI added one Java module for local date formats with
  `--add-modules ALL-DEFAULT,jdk.localedata`. In this combination `jpackage` built a runtime with only two modules, without
  the database and window parts, and still reported success. Starting the packaged app again after the change showed the
  error. The script now has an explicit list of modules.
- **The Start menu folder was called "Unknown".** The first version of the script did not set its name. This was found by
  reading the package inside the installer. The script now sets `--win-menu-group`.
- **A wrong link.** The AI wrote the link to the font project from memory. The license file in the project has another
  address, and the README now uses that one.
- **The user guide was too long.** The first version took about 13 pages with pictures, and the limit is 10. The length was
  measured, four pictures were removed and the list of problems became a table.
- **The practice changes broke tests, and the notes did not say so for the search.** The trial run showed that the test
  `CaseRulesTest` fails after the search change. The notes now explain which test fails and why.

**Not checked.** The installer itself was not run, so installing, the shortcuts on a real desktop, updating and
uninstalling still have to be tried by hand.

## 2026-12-24, last session: putting the parts together

**Purpose.** Join the four branches, test the whole app, finish the documents, the installer and the slides.

**Prompts (translated from Russian).** "Check it." Later: "Stop for now, make a commit, we will continue later." Then:
"Continue, we have 26 minutes."

**What the AI made.** The merge of the branches, a message for a damaged data file, window icons, `FullJourneyTest`,
`DocShots` (pictures for the documents), small design fixes, corrections in the user guide, the PDF files.

**How it was checked.** All tests in one project. `FullJourneyTest` goes the whole way of a user through the real
screens: create account, add data, backup, log out, wrong password, log in, delete, restore. The app was also started
with a damaged data file: it shows a message and does not change the file. The pictures were looked at one by one.

**What the AI got wrong.**
- **The warning before a restore was cut.** It ended with "All clients, cases and hearings you see now...", so the user
  could not read that the data will be replaced. All tests passed, because they read the text from memory and not from
  the screen. It was seen in a picture. Now every dialog in the tests is checked for cut text.
- **The first fix was only half right.** The AI removed the padding of the dialog and also deleted the line with the
  minimum height, because it seemed unnecessary. The new check failed for another dialog. Measuring the sizes showed
  that both changes are needed.
- **An edit that did nothing.** A script that changed `Dialogs.java` looked for Unix line endings, the file had Windows
  ones, and the script reported no error. The empty `git diff` showed it.
- **Two orders of buttons.** The parallel sessions put Save and Cancel in a different order in different forms. This was
  seen only when the parts were together.
