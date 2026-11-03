package pk.gov.pbs.tds_dev;

import pk.gov.pbs.formbuilder.models.RosterSection;
import pk.gov.pbs.tds.models.BlockAssignment;
import pk.gov.pbs.tds.models.BlockAssignmentStatus;
import pk.gov.pbs.tds.models.Household;
import pk.gov.pbs.tds.models.HouseholdAssignment;
import pk.gov.pbs.tds.models.InformationModel;
import pk.gov.pbs.tds.models.S1Model;
import pk.gov.pbs.tds.models.Structure;
import pk.gov.pbs.tds.util.MetaManifestBase;

public class MetaManifest extends MetaManifestBase {
    private static MetaManifest instance;

    public static final Class<?>[] MODEL = new Class[] {
            //Essential models from TDS submodule
            BlockAssignment.class, BlockAssignmentStatus.class, HouseholdAssignment.class, S1Model.class, InformationModel.class, Household.class, Structure.class
    };


    public static final Class<?>[] SECTION = new Class[] {
    };


    public String[] SECTION_IDENTIFIER = new String[] {
        "Information of Household", "Household Roster", "Education Section", "Medical Visits"
    };

    private MetaManifest(){}

    public static MetaManifest getInstance() {
        if (instance == null) {
            instance = new MetaManifest();
        }
        return instance;
    }

    @Override
    public Class<?>[] getSyncableModels() {
        return new Class[0];
    }

    @Override
    public Class<?>[] getModels() {
        return MODEL;
    }

    @Override
    public Class<?>[] getSections() {
        return SECTION;
    }

    @Override
    public String[] getSectionIdentifiers() {
        return SECTION_IDENTIFIER;
    }

    @Override
    public Class<?> getFormMenuActivity() {
        return null;
    }

    @Override
    public Class<? extends RosterSection> getRosterModel() {
        return null;
    }
}
