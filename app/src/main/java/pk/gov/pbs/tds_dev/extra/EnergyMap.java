package pk.gov.pbs.tds_dev.extra;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the section "Energy". Labels: {@code assets/energy}. */
public class EnergyMap extends QuestionnaireMap {
    private static final int HOURS_IN_DAY = 24;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.rbi("lighting").required().insert();
        builder.kbi("supplyHours").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, HOURS_IN_DAY)).insert();
    }
}
