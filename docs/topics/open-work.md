# open-work — what is still to do in TDS (2026-12-15)

**Summary:** from `docs/ROADMAP.md` and `docs/FRAMEWORK_AUDIT.md` §10–11. Verified against the files on 2026-12-15.

## First
- `app/.../MemberHealthFragment.java`: two unused imports, uncommitted (the user's unfinished work?).

## Findings not fixed (audit §10, DUS test campaign)
10.7 S3 changed answer does not re-check later questions (design) · 10.8 S4 specify dialog accepts anything ·
10.9 S4 small API issues. (10.1, 10.2, 10.4–10.6 fixed; 10.3 by design.)

## Findings not fixed (audit §11, Inputs test section)
 11.8–11.12 S2 (DoubleDualKBI validators, spinner placeholder accepted,
`SGExpenditureKBI4x` reverses digits, Checked with code label stores nothing, debug/release label difference) ·
**11.22 S2 login screen ships a literal password in every build** · 11.13–11.18 S3 · 11.19–11.21, 11.23 S4.

## Roadmap
Phase 0 set aside (user, 2026-12-15); Mapbox removed (§5.4). Phases 1–6 open (tests, S1/S2 bugs, current Android,
design cleanup, JSON form engine, docs) — `docs/ROADMAP.md`.

## History
- 2026-12-15: created from the roadmap and the audit.
- 2026-12-15: 11.1–11.5 were committed on 2026-12-01 (FormBuilder 63ae140); RadioChecked per option, answer tree,
  resume header fix, radio single answer and the app Inputs section committed (FormBuilder dfef57b..9e075ef, app 88f8a9c).
- 2026-12-15: 10.1 fixed (TDS 8a8485b) and checked on the T80 *(tested)*.
- 2026-12-15: 10.3 closed as by design (enumerators work section by section).
- 2026-12-15: 10.2 fixed (BlockBoundary is a framework model) *(tested on the T80)*.
- 2026-12-15: 10.4 (tested on the T80), 10.5 and 10.6 fixed, one test each.
- 2026-12-15: 11.6 fixed (save after every confirmed answer); member listing rule (completed, not deleted) *(tested on the T80)*.
- 2026-12-15: 4.7 fixed (location mode; passive at launch) *(T80)*; 4.8 by design, made explicit.
- 2026-12-15: 3.10 fixed (3.11 was fixed 2026-11-12).
- 2026-12-15: JSON `ShownWhen` for RadioChecked done; checked on the T80 (Trips "stay"); portal team to be told.
- 2026-12-15: 11.7 fixed (AutoComplete resume) *(T80)*.
- 2026-12-16: full Inputs run on the T80: completed and restored; new 11.24 (GridData blocks / resumes there), 11.25 (singular DateInput typed digits); seen again 11.8, 11.9, 11.14–11.16, 11.18.
- 2026-12-16: 11.8 and 11.15 fixed (task 001); 11.26 new (DualKBI validator).
