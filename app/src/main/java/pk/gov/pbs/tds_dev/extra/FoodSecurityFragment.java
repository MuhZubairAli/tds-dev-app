package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Food Security": meals per day and skipped meals. */
public class FoodSecurityFragment extends ExtraHouseholdFragment<FoodSecurity> {
    public FoodSecurityFragment() {
        super("food_security", FoodSecurity.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new FoodSecurityMap();
    }
}
