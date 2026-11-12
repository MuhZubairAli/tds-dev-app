package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Assets": motor vehicle and mobile phones. */
public class AssetsFragment extends ExtraHouseholdFragment<HouseholdAssets> {
    public AssetsFragment() {
        super("household_assets", HouseholdAssets.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new AssetsMap();
    }
}
