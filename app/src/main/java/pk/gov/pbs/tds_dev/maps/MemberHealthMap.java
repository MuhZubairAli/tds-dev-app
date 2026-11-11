package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;
import pk.gov.pbs.formbuilder.validator.RequiredValidator;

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
        builder.insertQuestion(builder.makeRBI("healthStatus", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("chronicIllness", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("illnessType", new RequiredValidator()))
                .setConditions(MapConditions.askOnlyIfYes("chronicIllness"));
        builder.insertQuestion(builder.makeKBI("doctorVisits", InputType.TYPE_CLASS_NUMBER,
                new NaturalNumberValidator(0, MAX_DOCTOR_VISITS)));
        builder.insertQuestion(builder.makeRBI("hospitalized", new RequiredValidator()));
        builder.insertQuestion(builder.makeKBI("hospitalNights", InputType.TYPE_CLASS_NUMBER,
                        new NaturalNumberValidator(1, MAX_HOSPITAL_NIGHTS)))
                .setConditions(MapConditions.askOnlyIfYes("hospitalized"));
        builder.insertQuestion(builder.makeRBI("smokes", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("disability", new RequiredValidator()));
    }
}
