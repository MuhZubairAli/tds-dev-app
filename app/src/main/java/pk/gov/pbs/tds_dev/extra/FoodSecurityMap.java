package pk.gov.pbs.tds_dev.extra;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.validator.NaturalNumberValidator;

/** Questions of the section "Food Security". Labels: {@code assets/food_security}. */
public class FoodSecurityMap extends QuestionnaireMap {
    private static final int MAX_MEALS = 10;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.kbi("mealsPerDay").inputType(InputType.TYPE_CLASS_NUMBER)
                .validator(new NaturalNumberValidator(1, MAX_MEALS)).insert();
        builder.rbi("skippedMeals").required().insert();
    }
}
