package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/**
 * Questions of the member health section. Labels: {@code assets/health}.
 * {@code illnessType} and {@code hospitalNights} are asked only after a "Yes" to the question
 * before them.
 */
public class MemberHealthMap extends QuestionnaireMap {
    private static final int MAX_DOCTOR_VISITS = 365;
    private static final int MAX_HOSPITAL_NIGHTS = 365;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.rbi("healthStatus").required().insert();
        builder.rbi("chronicIllness").required().insert();
        builder.rbi("illnessType").required().insert()
                .setConditions(MapConditions.askOnlyIfYes("chronicIllness"));
        builder.kbi("doctorVisits").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_DOCTOR_VISITS)).insert();
        builder.rbi("hospitalized").required().insert();
        builder.kbi("hospitalNights").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(1, MAX_HOSPITAL_NIGHTS)).insert()
                .setConditions(MapConditions.askOnlyIfYes("hospitalized"));
        builder.rbi("smokes").required().insert();
        builder.rbi("disability").required().insert();
    }
}
