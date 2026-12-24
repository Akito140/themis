## 2026-12-24, session 2: dotted columns, login and create account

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
