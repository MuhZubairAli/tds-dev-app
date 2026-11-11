package pk.gov.pbs.tds_dev;

import pk.gov.pbs.tds.util.MetaManifestBase;
import pk.gov.pbs.tds_dev.models.HouseholdRoster;
import pk.gov.pbs.tds_dev.models.HousingCondition;
import pk.gov.pbs.tds_dev.models.MemberHealth;
import pk.gov.pbs.tds_dev.models.MemberTrip;
import pk.gov.pbs.tds_dev.section_fragments.HousingConditionFragment;
import pk.gov.pbs.tds_dev.section_fragments.MemberHealthFragment;
import pk.gov.pbs.tds_dev.section_fragments.MemberTripsFragment;
import pk.gov.pbs.tds_dev.section_fragments.RosterFragment;

/**
 * The app's survey definition. Sections are numbered in the order they are registered and run
 * in TDS's {@code SectionFragmentsActivity}.
 */
public final class MetaManifest extends MetaManifestBase {
    private static final MetaManifest INSTANCE = new MetaManifest();

    private MetaManifest() {
        super();
        registerSections();
    }

    private void registerSections(){
        registerSection(RosterFragment.class, HouseholdRoster.class, "Roster");
        registerSection(HousingConditionFragment.class, HousingCondition.class, "Housing");
        registerSection(MemberHealthFragment.class, MemberHealth.class, "Health");
        registerSection(MemberTripsFragment.class, MemberTrip.class, "Trips");
    }

    public static MetaManifest getInstance() {
        return INSTANCE;
    }

    /** Demo data is not sent to a server. */
    @Override
    public Class<?>[] getSyncableModels() {
        return new Class<?>[0];
    }
}
