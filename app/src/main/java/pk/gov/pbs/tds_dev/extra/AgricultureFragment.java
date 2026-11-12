package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Agriculture": agricultural land and livestock. */
public class AgricultureFragment extends ExtraHouseholdFragment<Agriculture> {
    public AgricultureFragment() {
        super("agriculture", Agriculture.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new AgricultureMap();
    }
}
