package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.meta.ColumnCount;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;
import pk.gov.pbs.formbuilder.validator.RequiredValidator;

/** Questions of the housing section. Labels: {@code assets/housing}. */
public class HousingConditionMap extends QuestionnaireMap {
    private static final int MAX_ROOMS = 50;
    private static final int MAX_TOILETS = 20;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.insertQuestion(builder.makeRBI("dwellingType", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("ownership", new RequiredValidator()));
        builder.insertQuestion(builder.makeKBI("rooms", InputType.TYPE_CLASS_NUMBER,
                new NaturalNumberValidator(1, MAX_ROOMS)));
        builder.insertQuestion(builder.makeRBI("roofMaterial", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("drinkingWater", new RequiredValidator()));
        builder.insertQuestion(builder.makeRBI("cookingFuel", new RequiredValidator()));
        builder.insertQuestion(builder.makeKBI("toilets", InputType.TYPE_CLASS_NUMBER,
                new NaturalNumberValidator(0, MAX_TOILETS)));
        builder.insertQuestion(builder.makeMultiColCBI("facility", ColumnCount.DOUBLE, new RequiredValidator()));
    }
}
