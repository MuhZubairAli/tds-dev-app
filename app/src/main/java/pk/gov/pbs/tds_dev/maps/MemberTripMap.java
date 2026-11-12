package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the member trips section (one iteration per trip). Labels: {@code assets/trips}. */
public class MemberTripMap extends QuestionnaireMap {
    private static final int MAX_NIGHTS = 365;
    private static final int MAX_COMPANIONS = 50;
    private static final int MAX_COST = 10000000;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.kbi("destination").inputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS)
                .required().insert();
        builder.rbi("purpose").required().insert();
        builder.rbi("transport").required().insert();
        builder.kbi("nights").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_NIGHTS)).insert();
        builder.kbi("companions").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_COMPANIONS)).insert();
        builder.kbi("cost").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_COST)).insert();
        builder.rbi("satisfaction").required().insert();
    }
}
