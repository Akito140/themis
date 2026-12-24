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
