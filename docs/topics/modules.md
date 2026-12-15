# modules — the six TDS modules

**Summary:** Utils → DatabaseSchemaGenerator → Database → FormBuilder / GeoMap → TDS → app (a lower module never
depends on a higher one). Each module is a git submodule (public GitHub, PakistanBureauOfStatistics/TDS-*). Layout and
packages: `CLAUDE.md`.

- FormBuilder: inputs (singular and group), validators, section fragments, `QuestionnaireMap`, `ResumeRule`, answers tree
  (`answers.Answer` / `Answers`, 2026-12-01), RadioChecked per-option branches (`docs/plans/RADIO_CHECKED_PER_OPTION.md`).
- Question buttons: reset (tap on an unlocked question clears it; long press on a locked one unlocks it), lock, and
  "next" (on a locked question it scrolls to the next unlocked question and flashes it). Only "next" takes key
  focus (§10.4).
- Saving: the open entry is stored after each confirmed answer (`onAnswerConfirmed`, 300 ms), on `onStop`, and
  on a crash (confirmed answers only) (§10.1, §11.6) *(T80)*.
- Members: roster = every member not deleted; other sections = roster entry completed and not deleted
  (`MemberRules`, FormBuilder) *(T80)*.
- Row status (`Table.status`, every model): 0 = deleted, 1 = active, 11 = changed after it was synced (must be
  synced again; `updateStoreSectionModel` sets it when `sid > 0`), 100 = copied from another tablet. A row is
  synced when `sid` (the server's id, returned when the server confirms the insert) is not null (user, 2026-12-15).
- Location: (0, 0) = "not found" (`ILocationChangeCallback.notFound()`), never null; check
  `LocationUtils.isValidLocation()` (GeoMap). Service passive at launch, active when a screen needs it.
- Database: reflection-based ORM; Room vs custom ORM is a Phase 4 decision.
- GeoMap: osmdroid; offline map archives, else OpenStreetMap online tiles (Mapbox removed 2026-12-15) *(built)*.
- TDS: activities (login, main menu, listing, sections, sync); `JsonBasedQuestionnaireMap` reads `docs/JSON_FORM_FORMAT.md`.

## Open
- Public API per module (Phase 4); Gradle config unification (Phase 0, set aside).

## History
- 2026-12-15: created.
- 2026-12-15: question buttons and key focus (§10.4).
- 2026-12-15: saving and member listing rules.
- 2026-12-15: row status values and `sid` (user).
- 2026-12-15: location rules (§4.7, §4.8).
