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
