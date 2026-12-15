# How TDS knowledge is kept (MASTER_CONTEXT + topics)

**Summary:** `docs/MASTER_CONTEXT.md` is a one-line-per-topic index; each topic is a file in `docs/topics/`. Read the
index at the start of a session and only the topics the task needs. Same system as ProjectBR (each project keeps its own).

Rules:
1. Something significant learned or decided → its topic (or a new topic + one index line), in the same step.
2. Topic layout: title, **Summary**, details, **Open**, `## History` (dated lines, newest last).
3. Long documents (ROADMAP, AUDIT, DECISIONS, guides) stay the specification; topics summarise and link.
4. Dated lines; facts checked on code / tests / emulator marked *(tested)* / *(emulator)*; plans unmarked.
5. A topic stays under 150 lines; split when larger. Fix or remove wrong information at once.
6. The user's important instructions → [log](log.md), one dated line each.
7. Before committing topic changes: `python3 scripts/check_context.py`.
8. "mc" = MASTER_CONTEXT; "pin it" = save as a topic (or under **Open**) marked **pinned** in the index, no work yet.

## History
- 2026-12-15: system created for TDS when the workspace was reorganised (TDS docs moved into `tds-dev-app/docs`).
