package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;
import pk.gov.pbs.formbuilder.validator.RequiredValidator;

/** Questions of the member trips section (one iteration per trip). Labels: {@code assets/trips}. */
public class MemberTripMap extends QuestionnaireMap {
    private static final int MAX_NIGHTS = 365;
    private static final int MAX_COMPANIONS = 50;
    private static final int MAX_COST = 10000000;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.insertQuestion(builder.makeKBI("destination",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("purpose", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("transport", new RequiredValidator()));
        builder.insertQuestion(builder.makeKBI("nights", InputType.TYPE_CLASS_NUMBER,
                new NaturalNumberValidator(0, MAX_NIGHTS)));
        builder.insertQuestion(builder.makeKBI("companions", InputType.TYPE_CLASS_NUMBER,
                new NaturalNumberValidator(0, MAX_COMPANIONS)));
        builder.insertQuestion(builder.makeKBI("cost", InputType.TYPE_CLASS_NUMBER,
                new NaturalNumberValidator(0, MAX_COST)));
        builder.insertQuestion(builder.makeRBI("satisfaction", new RequiredValidator()));
    }
}
