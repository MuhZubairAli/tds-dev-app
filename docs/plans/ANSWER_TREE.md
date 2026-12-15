# Plan (draft 2026-12-01, parked): answers as a tree, read by variable name

**Status (2026-12-01):** parked. Priority now is rendering JSON forms and storing their data
(DECISIONS 2026-12-01). Decided so far: rules come from the section map (Java) or from the JSON form
(applied by `JsonBasedQuestionnaireMap`); meanings of codes are declared on the question itself
(see "Codes and concepts", updated); the rule syntax is our own for now and will change when the
portal team defines theirs.

Scope: FormBuilder, for future projects (past apps need not keep working). Replaces the
positional answers (`ValueStore[][]`, `getAnswerFrom("c3")[0][0]`, `ans[ans.length-3]`,
`setAnswers(ValueStore.One, phone)`) and the 25 hand-written `exportAnswer` / `importAnswer`.

## Pain points found in the LFS / HBS maps (assets/lfs_maps, assets/hbs_maps)

| Pain point | Example |
|---|---|
| Magic positions | `manager.getAnswerFrom("c3")[0][0]` (46x), `self.getAnswers()[2][0]`, `ans[ans.length-1]` / `ans[ans.length-3]` (HBS totals) |
| Walking input objects to read a value | `(GroupInputRadioChecked) askables[0]`, `girc.getSubInputs()[girc.getSubInputs().length-1]`, `ddkbi.getSubInput(2).getAnswer(0)` |
| Null handling by hand, easy to get wrong | LFS S4A c3: `self.hasAnswers() ? 0 : self.getAnswers()[0][0].toInt()` (inverted, FIXME) |
| Positional writes | `input.setAnswers(ValueStore.One, new ValueStore(phone))`, `calculatedTotals[2] = ...` |
| Each input has its own array shape | Annex `[desc, code]`, specifiable radio `[code, text]`, date `[d, m, y]`, RadioChecked radio + all sub-inputs |
| Two names for one answer | position in the array vs field name in the model (`c3`, `__c5`, `c17_desc`) |
| Conditions as anonymous classes returning strings | `new Question.Conditions() { PreCondition ... return NO_ERROR / SKIP }` (47x), roster "find the head" loop copied in many conditions |
| Stale values | answers of skipped / unselected parts stay in the stored row (audit 10.7) |

## Idea

Every input gives its answer as a small **tree of named nodes**. A node's name is the variable
name, which is also the model field / column. A question gives one tree per input (the
one-dimensional list asked for); the section keeps an index of all nodes by name, so a
condition reads any answer by name without knowing where it sits.

```
Answer {                       // immutable snapshot
  String index                 // "c3", "__c3", "c17_desc", "phoneNumber"
  ValueStore value             // own value or null
  List<Answer> children        // ordered, may be empty
  boolean applicable           // false: hidden / skipped / unselected branch -> stored as NULL
}
```

| Input | Tree |
|---|---|
| KBI `c6` | `c6 = 34` |
| RBI `c5` (option 14 specifiable) | `c5 = 14` -> `__c5 = "cousin"` |
| CBI `facility` | `facility` -> `facility1 = 1`, `facility2 = null`, ... |
| Annex `c17` | `c17 = "0311"` -> `c17_desc = "Teacher"` |
| Date `dob` | `dob` -> `doba = 15`, `dobb = 8`, `dobc = 1990` (+ `asDate()`) |
| Checked `s4c1_3` | `s4c1_3 = 1` -> its sub-inputs |
| RadioChecked `phoneType` | `phoneType = 1` -> branch of option 1 (applicable), branch of option 2 (`applicable = false`) |
| DoubleDualKBI `total` | `total` -> `totala1`, `totala2`, `totalb1`, `totalb2` |
| Grid / Section / GI question | children only |
| DataInput | leaf, `stored = false` (not written to the model) |
| Buttons | no node |

## Reading (conditions, validators, onAnswer)

`Answers` = the section's index of nodes by name. All reads are null-safe.

```java
a.intOf("c3")            // Integer or null (no NPE)
a.intOf("c6", 0)         // with default
a.is("c3", 1)            // false when unanswered / not applicable
a.in("phoneType", 1, 2)
a.has("c6")
a.text("respondentName")
a.node("phoneType").child("phoneNumber")
a.all("s5c0_")           // every node whose name starts with ... (grids, totals)
```

## Writing

`a.set("phoneType", 1); a.set("phoneNumber", phone);` -> routed to the input that owns the name.

## Model mapping

- `answer.flatten()` -> ordered `Map<String, ValueStore>`; not applicable -> NULL.
- Generic `fillModel` / restore: `model.set(name, value)` for every entry, and back. Inputs implement
  `answer()` and `restore(lookup)` only; the 25 export/import methods go away.
- The same map is a row for schema-from-JSON forms (no model class).
- At map build time all node names are checked against the model (or JSON schema): a missing field
  fails fast instead of silently losing answers (DUS finding).
- Optional typed view: `ctx.model(S4AModel.class)` = snapshot filled from the map.

## Conditions

```java
builder.kbi("c6").inputType(NUMBER).validator(new BetweenValidator<>(0, 99)).insert()
        .postCondition(ctx -> ctx.answers().is("c3", HEAD) && ctx.answers().intOf("c6", 0) < MIN_HHH_AGE
                ? Check.error(ErrorStatements.hhh_age_error) : Check.ok());

builder.rbi("c7").insert()
        .preCondition(ctx -> ctx.answers().intOf("c6", 0) < 10 ? Check.skip() : Check.ok());
```

`ctx`: `answers()`, `self()`, `household()` (roster helpers: `head()`, `members()`), `viewModel()`.
Result type `Check.ok() / error(code) / skip() / jumpTo("c12") / endSection()` instead of strings.

## Kinds of checks and conditions in HIES (assets/hies_maps, 41 maps, 11,300 lines, older framework)

| # | Kind | How often | Example | How it is written today |
|---|---|---|---|---|
| K1 | Required / range on one input | 360 Required, 53 Between, ~20 others | `new BetweenValidator(1, 12)` | validator object |
| K2 | Simple jump on a code | 26 | `new Jump(new ValueStore(16), "s1bq13")` | inside the validator |
| K3 | Skip / end section on a set of codes | 36 | `if ((ans >= 11 && ans <= 15) \|\| ans == 17) manager.changeQuestionRange("s1bq14")` | PostCondition |
| K4 | Consistency between questions of one entry | dozens | relation vs marital status vs age (S1A q6) | PostCondition returning an error code |
| K5 | Consistency with other members (roster) | 78 lookups | head already added, spouse gender, parent-child age difference | loop over `getSectionEntries()` / `getHouseholdMembers()` to find the head, copied in many conditions |
| K6 | Consistency with another section | several | S10A Q9 needs S1B q2 of the same member | `getSectionEntriesFor(S1BModel.class, ctx, "`sno`=" + id).get(0)` (SQL text) |
| K7 | Login / assignment context | ~10 | enumerator gender limits member age; pre-fill head name | `getLoginPayload().gender`, `getAssignment()` |
| K8 | Calculated fields | many | Q8 = Q6 x Q7; Q10 total = sum of Q11 A+B+C; balance-sheet totals | onAnswer / state-change listener: `askables[2].setAnswers(sum)`, `loadAnswerIntoInputView`, `lock()` |
| K9 | Inputs / options available by an earlier answer | 69 lock, 19 setValidator | S1B q2: options 1-10 or 11+ by q1; Q6/Q7 only if Q5 = 1 | state-change listener on UNLOCKED, by array position (`i > 9`) |
| K10 | Pre-fill / defaults | 77 loadAnswer | relation 2 -> marital status 2 | PreCondition `self.loadAnswer(...)` |
| K11 | Show / hide parts | 33 | data inputs ✔ / ❌ by a ratio | `askables[3].show()` posted on a handler |
| K12 | Filter a list | few | members spinner without younger members | `removeOptions` in PreCondition |
| K13 | Dates | 26 Calendar | date in the future | Calendar code in conditions |
| K14 | Error on one input of a group, built text | 14 highlight | unit price out of range, `Make.newStatement("Sum of Q11 (A+B+C) must ...")` | `girc.highlight()` + English text in code |
| K15 | Reference tables | 12 | unit price ranges per item code | DB queries in the map |

Common problems across all kinds: positions (`ans[1][2]`, `ans[3][0]`, `askables[length-1]`), casts to
input classes, by-hand null handling, logic split over listener / condition / validator for one rule,
English messages in code, a changed earlier answer does not re-check later questions (audit 10.7).

## Rules API on top of the tree (covers K1-K15)

One vocabulary, `Answers`, for: the open entry, a stored entry of another member, an entry of another
section. Rules are pure functions of `Answers` + context, so they can be unit tested without Android.

```java
// K2/K3 skip logic, declared on the question
builder.rbi("s1bq2").required().specify(18, ...).insert()
        .jump(Codes.of(16), "s1bq13")
        .jump(Codes.range(11, 15).and(17, 18), "s1bq14");
builder.rbi("s1bq14").insert().endSectionWhen(a -> a.intOf("s1bq14", 0) > 3);
builder.kbi("s1aq10").insert().askIf(a -> a.intOf("s1aq5", 0) >= 10);

// K4 consistency inside the entry
.check(a -> a.is("s1aq2", SPOUSE) && !a.is("s1aq6", MARRIED)
        ? Check.error(Errors.integrity, "s1aq2", "s1aq6") : Check.ok())

// K5 roster: one helper, roles configured once per survey (relation / gender / age columns, head code)
.check(ctx -> ctx.is("s1aq2", HEAD) && ctx.household().head().exists() && !ctx.editingHead()
        ? Check.error(Errors.head_already_added) : Check.ok())
.check(ctx -> ctx.is("s1aq2", SPOUSE) && ctx.household().head().is("s1aq4", ctx.intOf("s1aq4", 0))
        ? Check.error(Errors.invalid_spouse_gender) : Check.ok())

// K6 another section of the same member, no SQL text
Answers emp = ctx.section(S1BModel.class).currentMember();
.check(ctx -> emp.in("s1bq2", OWN_CULTIVATOR) && ctx.doubleOf("s10aq9a", 0) == 0
        ? Check.error(Errors.cultivator_needs_land).on("s10aq9a") : Check.ok())   // K14: highlight by name

// K8 calculated field: recomputed when a source changes, shown read-only
builder.calculated("s1bq8", a -> a.intOf("s1bq6", 0) * a.intOf("s1bq7", 0));
builder.calculated("s10aq10", a -> a.sum("s10aq11a", "s10aq11b", "s10aq11c"));

// K9 availability by an earlier answer, by name instead of position
.enabledWhen("s1bq6", a -> a.is("s1bq5", 1))
.optionsWhen(a -> a.is("s1bq1", 1) ? Codes.range(1, 10) : Codes.from(11))
.requiredWhen("s1bq7", a -> a.is("s1bq5", 1))

// K10 pre-fill
.prefill("respondentName", ctx -> ctx.is("rhhhrelation", 1) ? ctx.assignment().headName() : null)

// K13 dates, K15 reference tables
.check(a -> Dates.isFuture(a.date("s4aq3")) ? Check.error(Errors.date_is_in_future) : Check.ok())
UnitPriceRange r = ctx.lookup("itc", UnitPriceRange.class, itemCode);
```

- Messages: `Check.error(code, args...)` with the text in string resources (Urdu-ready), not built in code.
- **Dependency tracking:** `Answers` records which names a rule reads. When an earlier answer changes, the
  framework knows which later rules / calculated fields / enabled-states to re-run, and which answers
  become not applicable (fixes audit 10.7 and replaces state-change listeners).
- Testing: `TestAnswers.of("s1aq2", 2, "s1aq6", 1)` -> `assertEquals(Errors.integrity, rule.apply(a).code())`
  (the Drug Use Survey already keeps its checks in `pk.gov.pbs.dus.rules` with 39 such tests).
- The same vocabulary (`is`, `in`, `range`, `askIf`, `jump`, `calculated`, `enabledWhen`) is a candidate
  for the JSON rule language that DECISIONS postponed.

## Codes and concepts (added 2026-12-01)

Every survey has its own codes, even for the same question (head = 1 in one survey, 0 in another).
The framework must never contain a survey's codes. Today they leak into the modules:

| Leak | Where |
|---|---|
| English relationship and gender labels by code; gendered forms keyed to codes 2, 3, 5-10; `GENDER_MALE = 1`, `GENDER_FEMALE = 2` | TDS `MetaManifestBase` (`relationship[]`, `gender[]`, `getRelationshipLabel`) |
| Head = code 1 | TDS `RosterSectionFragment.RELATION_CODE_HEAD`, `RosterActivity` (`getRelationCode() == 1`) |
| Roster concept as abstract getters on the model | FormBuilder `HouseholdRosterSection.getRelationCode()` / `getGenderCode()` |
| Survey messages and variable descriptions | TDS `ErrorStatementsBase` (`head_not_married`, `addDatumDescriptor("c3", "[Relationship ...] (S4-Q3)")`) |
| Enumerator gender as a bare int from the server | `LoginPayload.gender` |

**Idea: rules and framework features speak concepts; each survey maps its codes to concepts once.**

- **Code list (domain):** a survey's list of codes with an optional concept per code:
  relationship: 1 = head, 2 = spouse, 3 = child, 5 = parent, ...; gender: 1 = male, 2 = female;
  marital status: 1 = never married, 2 = married, ... A concept can have several codes; a code can
  have several concepts (in-law = in_law + child_generation).
- **Binding:** variable -> code list (`s1aq2` and `rhhhrelation` both use "relationship").
- **Roles:** what framework features need: `roster.relation = s1aq2`, `roster.gender = s1aq4`,
  `roster.age = s1aq5`, `roster.name = s1aq1`.
- The framework defines the core concepts its own features need (relation: head, spouse; gender:
  male, female); surveys may add their own concepts (any name).
- Display labels (incl. "Husband" / "Wife") come from the survey's options, optionally a male / female
  label per code; nothing in the framework.

**Decided 2026-12-01: meanings are declared on the question itself** — each option of the roster
question is created with its code, and the meaning is attached there (not in a separate code book).
The framework collects them into the survey's code book when the form is loaded (a JSON form is read
whole, so all meanings are known before any section is built; for Java maps this still has to be
solved, e.g. by building the roster map's declarations first). The separate code-book form below
was the earlier proposal, kept for reference:

```java
// Java survey: in the app manifest
CodeBook.builder()
        .list("relationship").code(1, HEAD).code(2, SPOUSE).code(3, CHILD).code(5, PARENT)
        .list("gender").code(1, MALE).code(2, FEMALE).code(3, "transgender")
        .bind("s1aq2", "relationship").bind("rhhhrelation", "relationship").bind("s1aq4", "gender")
        .role(Roster.RELATION, "s1aq2").role(Roster.GENDER, "s1aq4").role(Roster.AGE, "s1aq5");
```

```json
"codebook": {
  "lists": {
    "relationship": {"1": ["head"], "2": ["spouse"], "3": ["child"], "5": ["parent"]},
    "gender": {"1": ["male"], "2": ["female"]}
  },
  "bindings": {"s1aq2": "relationship", "rhhhrelation": "relationship", "s1aq4": "gender"},
  "roles": {"roster.relation": "s1aq2", "roster.gender": "s1aq4", "roster.age": "s1aq5"}
}
```

On the question (decided form):

```java
builder.rbi("s1aq2").required().meaning(1, HEAD).meaning(2, SPOUSE).meaning(3, CHILD)
        .role(Roster.RELATION).insert();
```

```json
{"questionVariables": ["s1aq2"], "questionType": "RBI",
 "questionOptions": ["Head", "Spouse", "Son / Daughter"],
 "questionParameters": {"Role": "roster.relation", "Meanings": "1=head; 2=spouse; 3=child"}}
```

Rules and features then never contain a code:

```java
.check(when(is("s1aq2", SPOUSE)).and(not(is("s1aq6", MARRIED))), Errors.integrity, on("s1aq6"))
ctx.household().head()                // finds the member whose roster.relation has concept HEAD
codes.label("s1aq2", record)          // "Wife": option label, female form when the survey gives one
```

JSON: `{"is": ["s1aq2", "@spouse"]}` (concept) next to `{"is": ["s1aq2", 2]}` (code).

Checked when the survey / form loads (fails fast, names the problem): every concept used by a rule or
a framework feature is mapped (roster in use -> HEAD must be mapped); every mapped code exists in the
variable's options; every role points to an existing variable.

Clean-up that follows: remove the leaks above (labels and codes from `MetaManifestBase`,
`RELATION_CODE_HEAD`, `HouseholdRosterSection` getters, survey messages from `ErrorStatementsBase`);
map the server's enumerator gender to the gender concept at login.

## Alternatives considered

1. Flat map by variable name only: simplest, 1:1 with the model; loses structure and applicability.
   (The tree flattens to this map, so the tree includes it.)
2. Inputs write straight into the model, conditions read typed fields: typed and easy in Java, but
   no model class for JSON forms, UI coupled to the model, no applicability. Offered as the optional
   typed view above.

## Phases

A. `Answer`, `Answers` (live entry + stored entries), `Check`, condition context, roster helper; `answer()` built from today's inputs (read only). Tests.
A2. Rules API: jump / askIf / endSectionWhen / check / calculated / enabledWhen / optionsWhen / requiredWhen / prefill, with dependency tracking.
B. `restore`, generic fill/restore, name check at build time; remove export/import per input.
C. RadioChecked per option (`RADIO_CHECKED_PER_OPTION.md`) on the tree: branches = children with
   `applicable`; its answers-array part is dropped.
D. Remove positional APIs (`getAnswers()[][]`, `getAnswerFrom`, `setAnswers(ValueStore...)`),
   port the demo app.
