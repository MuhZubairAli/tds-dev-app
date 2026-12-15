# 002 — `survey.json` format: classes, parser, checks

- **Owner:** architect (Claude) · **Branch:** `main` (TDS module, app docs)
- **Plan:** `docs/plans/JSON_SECTIONS.md` (file format table) · **Needed by:** 003, 004

## API (TDS module, package `pk.gov.pbs.tds.survey`, plain Java except `fromAsset`)
```java
public enum SectionType { HOUSEHOLD, ROSTER, MEMBER, ITERATIVE_MEMBER;     // JSON: household, roster, member, iterativeMember
    public static SectionType of(String json); }                          // IllegalArgumentException for others

public final class JsonSurvey {
    public static JsonSurvey fromJson(String json);                       // parses + check(); IllegalArgumentException lists every problem
    public static JsonSurvey fromAsset(Context context, String assetName) throws IOException;
    public int getFormatVersion();
    public List<JsonSection> getSections();                               // in file order = section numbers
    public JsonSection getSection(int number);
    public static List<String> problems(String json);                     // same checks, as a list (for tests / tools)
}

public final class JsonSection {
    public String getId(); public SectionType getType();
    public Class<? extends PrimaryModel> getModelClass();
    @Nullable public EligibilityRule getEligibility();
    public String getIterationLabel();                                    // "{ino}" if not given
    public JsonQuestion[] getQuestions();
}

public final class EligibilityRule implements MemberEligibilityCriteria { // ageMin, ageMax, gender[], relation[]
    public boolean isEligible(HouseholdRosterSection member, ViewModelSection viewModel); }

public final class IterationLabel { public static String format(String template, PrimaryModel model); }

public final class ModelFields {                                          // which model fields a question stores
    public static List<String> storedFields(JsonQuestion question);       // per type, incl. "__x", "<x>a", CBI codes, group parts
    public static List<String> missingIn(Class<?> model, JsonSection section); }
```

## Checks (each problem names the section and, if any, the question)
`formatVersion` 1; ≥ 1 section; unique `id`; known `type`; `model` class exists and fits the type; exactly one
`roster` section if any section is `member` / `iterativeMember`; `eligibility` / `iterationLabel` only where allowed;
`iterationLabel` placeholders are fields of the model; every question passes `JsonQuestionOptions.check`; every
stored field exists in the model (`ModelFields.missingIn`).

## Tests (TDS `src/test`)
`JsonSurveyTest`: a valid two-section file; each check above refuses a wrong file with its message.
`EligibilityRuleTest`: age bounds inclusive, missing age, gender / relation lists, all combined.
`IterationLabelTest`: `{ino}`, a field, a missing value. `ModelFieldsTest`: every question type's fields.
