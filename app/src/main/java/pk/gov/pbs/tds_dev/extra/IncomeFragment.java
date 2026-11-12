package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Income": main income source and number of earners. */
public class IncomeFragment extends ExtraHouseholdFragment<HouseholdIncome> {
    public IncomeFragment() {
        super("income", HouseholdIncome.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new IncomeMap();
    }
}
