package pk.gov.pbs.tds_dev.extra;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the section "Assets". Labels: {@code assets/household_assets}. */
public class AssetsMap extends QuestionnaireMap {
    private static final int MAX_PHONES = 50;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.rbi("vehicle").required().insert();
        builder.kbi("mobilePhones").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_PHONES)).insert();
    }
}
