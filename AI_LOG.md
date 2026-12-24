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

