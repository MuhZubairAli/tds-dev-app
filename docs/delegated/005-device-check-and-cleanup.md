# 005 — T80 check of every JSON section, then remove the Java sections

- **Owner:** architect (Claude) · **Depends on:** 003 and 004 merged
1. On the T80: each of the 13 sections opens from `survey.json`; answers, resume, per-answer save, member and
   iteration selection, skip jumps; compare stored rows with the Java version for Inputs, Roster, Health, Trips.
2. ~~Remove the old `MetaManifest`, maps, fragments and label files of the demo app~~ — **cancelled 2026-12-16 (user): apps will be built both ways (Java classes and JSON file), so the Java version stays.**
3. Docs: `JSON_FORM_FORMAT.md` (survey file), DECISIONS, ROADMAP, topics; push.

## Status (2026-12-16)
Step 1 done on the T80 with `survey.json`: all 13 tabs open from the file; stored entries of Inputs, Roster,
Housing, Health (member spinner, `{:name}`), Trips (member + iteration spinner, labels "Trip 1: Islands",
"Trip 2: Lahore"), Assets, Water & Sanitation and Remarks resume as completed with their answers; Agriculture,
Energy, Food Security and Migration were filled new and Income finished; the stored rows hold exactly the given
answers, no earlier value changed (database compared before / after). Validator message checked (Energy hours 30
refused, "between 0 and 24"). Found and fixed 11.27 (resumed G13 empty); noted 11.28 (FormContext rows).
Not checked again here: skip jumps of Health (checked with the preview file), crash save.
Survey note: Migration asks "How many members moved away?" also after "No" (same as the Java map; a Jump would fix it).
