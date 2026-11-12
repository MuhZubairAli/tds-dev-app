package pk.gov.pbs.tds_dev.extra;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the section "Agriculture". Labels: {@code assets/agriculture}. */
public class AgricultureMap extends QuestionnaireMap {
    private static final int MAX_LIVESTOCK = 9999;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.rbi("ownsLand").required().insert();
        builder.kbi("livestock").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_LIVESTOCK)).insert();
    }
}
