package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Migration": members who moved away. */
public class MigrationFragment extends ExtraHouseholdFragment<Migration> {
    public MigrationFragment() {
        super("migration", Migration.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new MigrationMap();
    }
}
