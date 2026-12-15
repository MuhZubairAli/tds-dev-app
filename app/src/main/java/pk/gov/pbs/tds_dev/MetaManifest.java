package pk.gov.pbs.tds_dev;

import pk.gov.pbs.tds.util.MetaManifestBase;
import pk.gov.pbs.tds_dev.extra.Agriculture;
import pk.gov.pbs.tds_dev.extra.AgricultureFragment;
import pk.gov.pbs.tds_dev.extra.AssetsFragment;
import pk.gov.pbs.tds_dev.extra.Energy;
import pk.gov.pbs.tds_dev.extra.EnergyFragment;
import pk.gov.pbs.tds_dev.extra.FoodSecurity;
import pk.gov.pbs.tds_dev.extra.FoodSecurityFragment;
import pk.gov.pbs.tds_dev.extra.HouseholdAssets;
import pk.gov.pbs.tds_dev.extra.HouseholdIncome;
import pk.gov.pbs.tds_dev.extra.IncomeFragment;
import pk.gov.pbs.tds_dev.extra.Migration;
import pk.gov.pbs.tds_dev.extra.MigrationFragment;
import pk.gov.pbs.tds_dev.extra.Remarks;
import pk.gov.pbs.tds_dev.extra.RemarksFragment;
import pk.gov.pbs.tds_dev.extra.Sanitation;
import pk.gov.pbs.tds_dev.extra.SanitationFragment;
import pk.gov.pbs.tds_dev.inputs.AllInputs;
import pk.gov.pbs.tds_dev.inputs.AllInputsFragment;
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
        registerSections();
    }

    private void registerSections(){
        // one question for every input of FormBuilder
        registerSection(AllInputsFragment.class, AllInputs.class, "Inputs");
        
        registerSection(RosterFragment.class, HouseholdRoster.class, "Roster");
        registerSection(HousingConditionFragment.class, HousingCondition.class, "Housing");
        registerSection(MemberHealthFragment.class, MemberHealth.class, "Health");
        registerSection(MemberTripsFragment.class, MemberTrip.class, "Trips");

        // small extra sections, only to test the UI with a high number of sections
        registerSection(AssetsFragment.class, HouseholdAssets.class, "Assets");
        registerSection(AgricultureFragment.class, Agriculture.class, "Agriculture");
        registerSection(IncomeFragment.class, HouseholdIncome.class, "Income");
        registerSection(EnergyFragment.class, Energy.class, "Energy");
        registerSection(SanitationFragment.class, Sanitation.class, "Water & Sanitation");
        registerSection(FoodSecurityFragment.class, FoodSecurity.class, "Food Security");
        registerSection(MigrationFragment.class, Migration.class, "Migration");
        registerSection(RemarksFragment.class, Remarks.class, "Remarks");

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
