# AI Usage

This document records how I used Claude (via the Claude Code agent in IntelliJ IDEA) while building patient-service: what it helped with and where I kept control. Entries are maintained with the project's `/ai-usage` skill.

1. Created a Claude Code skill (`/ai-usage`, in `.claude/skills/ai-usage/`) that adds, edits, or deletes entries in this file, so every use of Claude on the project gets recorded consistently.
2. Used IntelliJ IDEA's built-in AI code completion while writing code. Its suggestions are now mostly accurate and save time (earlier versions were often wrong), but I still review and edit every suggestion before keeping it.
3. Used Claude to create a `Makefile` with shortcut commands for building, testing, and running the service with Gradle and Docker Compose.
4. Used Claude to write `README.md` instructions for starting the app, stopping it, and following its logs, both with `make` targets and with the equivalent `docker compose` commands.
