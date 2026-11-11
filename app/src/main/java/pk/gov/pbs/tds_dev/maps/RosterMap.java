package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;
import pk.gov.pbs.formbuilder.validator.RequiredValidator;

/** Questions of the roster section. Labels: {@code assets/roster}. */
public class RosterMap extends QuestionnaireMap {
    private static final int MAX_AGE = 120;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.insertQuestion(builder.makeKBI("name",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("relation", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("gender", new RequiredValidator()));
        builder.insertQuestion(builder.makeKBI("age", InputType.TYPE_CLASS_NUMBER,
                new NaturalNumberValidator(0, MAX_AGE)));
        builder.insertQuestion(builder.makeRBI("marital", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("education", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("employed", new RequiredValidator()));
        builder.insertQuestion(builder.makeKBI("occupation",
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, new RequiredValidator()))
                .setConditions(MapConditions.askOnlyIfYes("employed"));
    }
}
