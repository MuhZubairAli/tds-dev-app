package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Water & Sanitation": toilet type and waste disposal. */
public class SanitationFragment extends ExtraHouseholdFragment<Sanitation> {
    public SanitationFragment() {
        super("sanitation", Sanitation.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new SanitationMap();
    }
}
