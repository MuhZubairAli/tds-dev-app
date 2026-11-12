package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.meta.ColumnCount;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the roster section. Labels: {@code assets/roster}. */
public class RosterMap extends QuestionnaireMap {
    private static final int MAX_AGE = 120;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.kbi("name").inputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS)
                .required().insert();
        builder.rbi("relation").columnCount(ColumnCount.DOUBLE).required().insert();
        builder.rbi("gender").required().insert();
        builder.kbi("age").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_AGE)).insert();
        builder.rbi("marital").columnCount(ColumnCount.DOUBLE).required().insert();
        builder.rbi("education").required().insert();
        builder.rbi("employed").required().insert();
        builder.kbi("occupation").inputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                .required().insert()
                .setConditions(MapConditions.askOnlyIfYes("employed"));
    }
}
