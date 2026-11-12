package pk.gov.pbs.tds_dev.maps;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.meta.ColumnCount;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the housing section. Labels: {@code assets/housing}. */
public class HousingConditionMap extends QuestionnaireMap {
    private static final int MAX_ROOMS = 50;
    private static final int MAX_TOILETS = 20;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.rbi("dwellingType").required().insert();
        builder.rbi("ownership").required().insert();
        builder.kbi("rooms").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(1, MAX_ROOMS)).insert();
        builder.rbi("roofMaterial").required().insert();
        builder.rbi("drinkingWater").required().insert();
        builder.rbi("cookingFuel").required().insert();
        builder.kbi("toilets").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(0, MAX_TOILETS)).insert();
        builder.cbi("facility").columnCount(ColumnCount.DOUBLE).required().insert();
    }
}
