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
