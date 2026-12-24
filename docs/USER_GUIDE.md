# Themis: user guide

Themis is a program for a lawyer who works alone. It keeps your clients, your cases and your court hearings in
one place, on your own computer. It works without the internet.

This guide shows how to install Themis, how to use every part of it, and how to keep your data safe.

**Contents:** [1. Install](#1-install-themis) · [2. Create your account](#2-create-your-account) ·
[3. Log in and log out](#3-log-in-and-log-out) · [4. Clients](#4-clients) · [5. Cases](#5-cases) ·
[6. Hearings](#6-hearings) · [7. Report](#7-report) · [8. Backup and restore](#8-backup-and-restore) ·
[9. If you forget the password](#9-if-you-forget-the-password) · [10. Uninstall](#10-uninstall-themis) ·
[11. Common problems](#11-common-problems)

---

## 1. Install Themis

**What you need:** a computer with Windows 10 or Windows 11 and about 200 MB of free space. You do not need
to install anything else, and you do not need administrator rights.

1. Download the file `Themis-1.0.0.exe` from the Releases page of the project.
2. Double click the file.
3. Windows may show a blue window with the text "Windows protected your PC". See below what to do.
4. Click **Next**. Themis suggests a folder for the program. You can keep it or choose another one.
5. Click **Next**, then **Install**, and wait until the installation ends. Click **Finish**.

Themis is now in the Start menu, and there is a Themis icon on your desktop. Double click the icon to start.

![Installer window](img/installer.png)

### The blue Windows warning

Windows shows this warning for programs from publishers it does not know. Big companies pay for a digital
signature. Themis is a student project and does not have one, so Windows cannot tell who made it.

If you downloaded the file from the Releases page of the project:

1. Click **More info** in the blue window.
2. Click **Run anyway**.

If you got the file from somewhere else, for example in a message, do not run it. Download it again from the
Releases page.

![Windows warning with the Run anyway button](img/smartscreen.png)

### Install a newer version

Close Themis, then run the new installer. It replaces the old program. Your clients, cases and hearings stay
where they are. It is still a good habit to make a backup first (section 8).

---

## 2. Create your account

When you start Themis for the first time, it asks you to create an account.

1. **Username.** Any name you like.
2. **Password.** At least 8 characters. A long phrase that you can remember is better than a short word.
3. **Confirm password.** Type the same password again.

If something is not right, Themis shows a message and you can correct it.

![Create account screen](img/setup.png)

> **Important.** Your password is the only key to your data. Nobody can reset it: not the author of the
> program and not a computer specialist. Please read section 9 before you choose a password, and keep a
> written copy in a safe place, for example with your important papers.

There is one account in Themis. The program is made for one person.

---

## 3. Log in and log out

Every time you start Themis, it asks for your username and password. Nothing else in the program can be
opened before that.

![Login screen with three columns](img/login.png)

### If you make a mistake

Themis says "Invalid username or password". It does not say which of the two was wrong, because this would
help a stranger who tries to guess.

Look at the column in the middle of the login screen. It is built from five round blocks. Every failed attempt
takes one block away, so you can see how many attempts are left.

After 5 wrong passwords in a row, login is blocked for 30 seconds. Wait, and then you have five new attempts.
Your data is not deleted, no matter how many times you make a mistake.

### Log out

Click **Log out** at the top right. Themis goes back to the login screen and forgets the key to your data. Do
this when you leave your desk. Closing the window also logs you out.

---

## 4. Clients

At the top of the window you see the parts of the program: **Cases**, **Clients**, **Hearings** and
**Report**. On the right there are **Back up**, **Restore** and **Log out**.

Start with **Clients**, because every case belongs to a client.

![Clients screen](img/clients.png)

**Add a client.** Click **Add client**. Type the full name and the phone number, then save. Write the phone in
the international form, with a plus sign and the country code, for example `+996 555 123 456`.

**Change a client.** Click the client in the table, then **Edit**. Correct the name or the phone and save.

**Delete a client.** Click the client in the table, then **Delete**. Themis asks you to confirm. A deleted
client cannot be brought back, except from a backup.

**A client who has cases cannot be deleted.** This protects you from losing cases by accident. If you really
want to delete the client, delete the cases first, or open each case and choose another client in it.

---

## 5. Cases

**Cases** is the first thing you see after you log in. It is a table with all your cases.

![Cases screen with a selected case](img/cases.png)

### Add a case

Click **Add case** and fill in the form.

| Field | What to write |
|---|---|
| Client | Choose the client from the list. |
| Case number | The number of the case. Two cases cannot have the same number. |
| Opened on | The date when the case was opened: year, month, day, for example `2026-12-24`. |
| Category | Civil, Family, Labour, Criminal or Administrative. |
| Stage | Filed, Preparation, In court or Decided. |
| Notes | Anything you want to remember. Only you can read the notes. |

If a field is empty or wrong, Themis tells you what to correct. Nothing is saved until everything is right.

### Find a case

- Type a part of the case number or a part of the client's name in the search field. The table shows only the
  cases that match.
- Choose a stage in the filter to see only the cases at that stage.
- You can use both at the same time.

If you miss a case in the table, clear the search field and set the filter to all stages.

### The column of a case

Click a case in the table. Next to the table you see a column built from four blocks. The blocks are the
stages of the case: **Filed**, **Preparation**, **In court** and **Decided**. The stages that are already
reached are solid. The stages that are still ahead are only a faint outline.

When the case moves on, open it for editing and choose the next stage. The column grows.

### Change or delete a case

Click the case, then **Edit** or **Delete**. Themis asks you to confirm before it deletes anything.

> **When you delete a case, all its hearings are deleted too.** If the case is finished, you do not have to
> delete it. Set the stage to Decided and keep it for your records.

---

## 6. Hearings

**Hearings** is your court schedule.

![Hearings screen](img/hearings.png)

You can look at **Upcoming** hearings, **Past** hearings or **All** of them. Every line shows the date, the time,
the case number, the client, the court and the room.

**Add a hearing.** Click **Add hearing**, choose the case, and write the date, the time and the court. Write the
date as year, month, day, for example `2027-01-15`, or choose it in the calendar. Write the time in the 24 hour
form, for example `09:30` or `14:00`. If you do not know the room yet, leave it empty and add it later.

**Two hearings at the same date and time are refused.** You cannot be in two courts at once, so Themis warns you
and you can check the date.

**Change or delete a hearing.** Click it in the table, then **Edit** or **Delete**. Themis asks you to confirm
before it deletes a hearing.

---

## 7. Report

**Report** shows your work on one page. You do not have to fill in anything.

- **Hearings in the next 7 days.** What you have to prepare for now.
- **Cases by stage.** Four columns, one for each stage. The higher the column, the more cases are at that stage.
- **Top 5 clients.** The clients with the largest number of cases.

The report always shows the current data. If you add a hearing and open the report again, the hearing is there.

![Report screen](img/report.png)

---

## 8. Backup and restore

All your data is in one file on your computer. If the computer breaks or is stolen, the data is gone, unless you
have a backup. A backup is a copy of all your clients, cases and hearings in one file.

### Make a backup

1. Click **Back up** at the top of the window.
2. Choose a folder and a name for the file. A name with the date helps you find the right backup later.
3. Click **Save**.

**Keep backups in another place**, not only on the same computer: on a USB drive, on an external disk or in your
cloud storage. Names, phone numbers and notes stay encrypted in the backup. Case numbers, dates, courts and
rooms can be read by a person who opens the file with a special program, so do not leave it where anyone can
take it.

**How often?** Once a week is a good rule. Make one more after a day with many changes.

### Restore a backup

> **Restoring replaces everything.** The clients, cases and hearings that you see now are replaced with the ones
> from the backup. Everything you added after that backup is lost. If you are not sure, make a new backup of the
> current data first.

1. Click **Restore** at the top of the window.
2. Choose the backup file.
3. Themis asks you to confirm that the current data will be replaced. Confirm it.
4. Themis goes back to the login screen. Log in with the username and the password **that you had when you made
   the backup**.

If you choose a wrong file by mistake, Themis says that it is not a Themis backup, and nothing changes.

![Question before restoring](img/restore.png)

### Move to a new computer

1. On the old computer, make a backup and copy the file to a USB drive.
2. On the new computer, install Themis and start it.
3. Themis asks you to create an account. Create one. You need it only for the next step.
4. Click **Restore** and choose the file from the USB drive.
5. Log in with your **old** username and password. The account from step 3 is gone, and your data is back.

---

## 9. If you forget the password

**Your data cannot be recovered without the password.** There is no "forgot password" button, and this is not a
missing feature.

Themis turns your password into the key that locks the names, the phone numbers and the notes. The password and
the key are not written anywhere on the computer. That is why a thief who has your laptop cannot read your data.
It is also why nobody can open it for you.

**A backup does not help here.** A backup protects you when you lose the computer. It does not protect you when
you lose the password, because the backup is locked with the same password.

What you can do:

- Try again calmly. Check Caps Lock and the keyboard language. You can try as many times as you need, with a
  pause of 30 seconds after every five mistakes.
- Look for the written copy of the password.
- If you had another password at the time of an older backup, and you remember that one, the older backup can
  still be opened with it.

If nothing helps, you can only start again with empty data:

1. Close Themis.
2. Open the folder `C:\Users\<your name>` in File Explorer and find the folder `.themis`.
3. Rename it, for example to `.themis-old`. Do not delete it: you may remember the password later.
4. Start Themis and create a new account.

If you remember the old password, close Themis, rename the new folder `.themis` to something else, and give the old
folder its name `.themis` back.

---

## 10. Uninstall Themis

1. Close Themis.
2. Open **Settings**, then **Apps**, then **Installed apps**. In Windows 10 it is called **Apps and features**.
3. Find **Themis** in the list and choose **Uninstall**.

**Your data stays on the computer.** Only the program is removed. If you install Themis again later, you can log in
with the same username and password and continue.

If you also want to delete the data, delete the folder `.themis` in `C:\Users\<your name>`. After that only a
backup can bring the data back. Backup files that you saved in other places are not deleted.

---

## 11. Common problems

| Problem | What to do |
|---|---|
| Windows says "Windows protected your PC" | This is normal for a program without a digital signature. See section 1. |
| "Invalid username or password", but you are sure they are right | Check Caps Lock and the keyboard language. Capital and small letters are different, also in the username. After restoring a backup, use the username and the password from the time of that backup. |
| Login is blocked | There were 5 wrong passwords in a row. Wait 30 seconds. |
| Login takes a moment | This is on purpose. The slow check stops a thief from trying millions of passwords quickly. |
| A client cannot be deleted | The client has cases. Delete them or choose another client in them. |
| The phone number is not accepted | Start with a plus sign and the country code: `+996 555 123 456`. |
| The date is not accepted | Write the year first, then the month and the day: `2026-12-24`. |
| A hearing is not saved | Read the message in the form. Most often there is already another hearing at the same date and time. |
| A case is not in the table | Clear the search field and set the filter to all stages. |
| "This file is not a Themis backup" | The file was made by another program or is damaged. Choose a file that you saved with **Back up**. Your current data did not change. |
| The backup is not saved | Check that the USB drive is connected and has free space, or choose another folder, for example Documents. |
| Themis is open twice and shows different data | Two windows do not tell each other about changes. Close one of them. |
| Themis does not start | Restart the computer. If it does not help, install Themis again: your data stays. If it still does not start, the data file may be damaged. Rename the folder `.themis` as in section 9, start Themis, create an account and restore your last backup. |
