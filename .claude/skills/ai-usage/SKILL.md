---
name: ai-usage
description: Add, edit, or delete numbered entries in ai-usage.md, the project's log of how Claude (in IntelliJ) was used to build patient-service. Use when the user runs /ai-usage, asks to record or log AI usage, or asks to change or remove an entry in ai-usage.md.
---

# ai-usage

Maintain `ai-usage.md` at the repo root. It is a short, honest record of where Claude (the Claude Code agent in IntelliJ IDEA) helped on this project — scaffolding, code, tests, docs, debugging, reviews — and what the developer did themselves.

## Determine the mode

Infer from the arguments or request:

- **Add** (default) — e.g. `/ai-usage`, `/ai-usage add <text>`, "log this".
- **Edit** — e.g. `/ai-usage edit 3 <new text>`, `/ai-usage edit <keyword> ...`.
- **Delete** — e.g. `/ai-usage delete 2`, `/ai-usage remove <keyword>`.

## Steps

1. Read `ai-usage.md`. If it is missing or empty, create it with this structure:

   ```markdown
   # AI Usage

   This document records how I used Claude (via the Claude Code agent in IntelliJ IDEA) while building patient-service: what it helped with and where I kept control. Entries are maintained with the project's `/ai-usage` skill.
   ```

2. Apply the change:
   - **Add:** If no text was given, summarize what Claude did in the current session. Append one entry at the end of the list, numbered one higher than the last entry (e.g. `4. `). Write it in past tense, in one or two sentences, naming the files or features involved. Skip it if an existing entry already covers the same work, and offer to edit that entry instead.
   - **Edit:** Find the target entry by its number or by keyword. Rewrite it and keep its number and position.
   - **Keep the developer's voice (Add and Edit):** When the user gives text, keep their tone and feelings in the entry. Keep emoticons and emoji (e.g. `XD`, `:)`) exactly as written, along with any humour, frustration, or pride. You may fix spelling and grammar and add file or feature details, but do not make the entry sound neutral or formal or take out how they felt.
   - **Delete:** Find the target entry and show it. If more than one entry matches, or the match is uncertain, ask before removing it. After removing it, renumber the remaining entries so they run 1, 2, 3, … with no gaps.

3. Entries are a numbered list (`1. `, `2. `, …) with explicit, sequential numbers, so the user can refer to them by number. Keep the `# AI Usage` heading and intro paragraph unchanged. Keep entries in chronological order. Do not modify any other file.

4. Show the user the entry or entries you added, changed, or removed, with their numbers. If you renumbered entries, say so. Do not commit.
