package pk.gov.pbs.tds_dev.extra;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the section "Migration". Labels: {@code assets/migration}. */
public class MigrationMap extends QuestionnaireMap {
    private static final int MAX_MOVED = 50;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.rbi("movedAway").required().insert();
        builder.kbi("movedCount").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_MOVED)).insert();
    }
}
