---
description: Show what's left in the backlog and pick what to do next
argument-hint: "[idea to start on, or a new idea to add]"
---

Read `BACKLOG.md` and check `git log --oneline -10` and `git status` for ideas that are already done or in progress.

The user wrote: "$ARGUMENTS"

- **Nothing written:** list what's left, grouped as in the file, one short line each and numbered so the user can answer with a number. Recommend one to do next and say why. Don't change any files or start building.
- **An idea from the list (name or number):** start on it. If it has open questions that change what gets built, ask them first.
- **A new idea:** add it to the section where it fits, in the same style, and confirm in one line.

When an idea is finished, remove it from `BACKLOG.md` as part of the same change. If only part of it is done, update the text to what's left.
