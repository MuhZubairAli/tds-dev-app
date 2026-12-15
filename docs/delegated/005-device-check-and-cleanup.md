# 005 — T80 check of every JSON section, then remove the Java sections

- **Owner:** architect (Claude) · **Depends on:** 003 and 004 merged
1. On the T80: each of the 13 sections opens from `survey.json`; answers, resume, per-answer save, member and
   iteration selection, skip jumps; compare stored rows with the Java version for Inputs, Roster, Health, Trips.
2. Remove the old `MetaManifest`, maps, fragments and label files of the demo app; keep the models.
3. Docs: `JSON_FORM_FORMAT.md` (survey file), DECISIONS, ROADMAP, topics; push.
