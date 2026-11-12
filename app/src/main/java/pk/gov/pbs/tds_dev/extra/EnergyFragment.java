package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Energy": lighting source and hours of electricity. */
public class EnergyFragment extends ExtraHouseholdFragment<Energy> {
    public EnergyFragment() {
        super("energy", Energy.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new EnergyMap();
    }
}
