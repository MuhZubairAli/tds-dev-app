package pk.gov.pbs.tds_dev.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import pk.gov.pbs.database.schema.generator.annotations.NotNull;
import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.database.schema.generator.annotations.Unique;
import pk.gov.pbs.formbuilder.models.HouseholdRosterSection;
import pk.gov.pbs.formbuilder.models.annotations.PrimaryIdentifier;
import pk.gov.pbs.formbuilder.models.annotations.SecondaryIdentifier;
import pk.gov.pbs.formbuilder.models.annotations.TertiaryIdentifier;
import pk.gov.pbs.tds.CustomApplicationBase;

/**
 * Household roster (one row per member). Plain DB/JSON model: public fields are the
 * table columns and their names must match the question indexes in {@code RosterMap}.
 */
// version bumped when columns were added (onUpgrade recreates the tables)
@Table(name = "Roster", version = 2)
public class HouseholdRoster extends HouseholdRosterSection {
    @NotNull
    @Expose
    @Unique
    @PrimaryIdentifier
    @SerializedName("PCode")
    public String pcode;

    @NotNull
    @Expose
    @Unique
    @SecondaryIdentifier
    @SerializedName("HHNo")
    public Integer hhno;

    @NotNull
    @Expose
    @Unique
    @TertiaryIdentifier
    @SerializedName("SNo")
    public Integer sno;

    @Expose
    public String name;

    @Expose
    public Integer relation;

    @Expose
    public Integer gender;

    @Expose
    public Integer age;

    @Expose
    public Integer marital;

    @Expose
    public Integer education;

    @Expose
    public Integer employed;

    @Expose
    public String occupation;

    public HouseholdRoster() {
        super();
        operatorId = CustomApplicationBase.getUsername();
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Integer getRelationCode() {
        return relation;
    }

    @Override
    public Integer getGenderCode() {
        return gender;
    }

    @Override
    public Integer getAge() {
        return age;
    }

    @Override
    public Integer getMaritalStatus() {
        return marital;
    }

    @Override
    public String getPrimaryIdentifier() {
        return pcode;
    }

    @Override
    public void setPrimaryIdentifier(String primaryIdentifier) {
        pcode = primaryIdentifier;
    }

    @Override
    public Integer getSecondaryIdentifier() {
        return hhno;
    }

    @Override
    public void setSecondaryIdentifier(Integer secondaryIdentifier) {
        hhno = secondaryIdentifier;
    }

    @Override
    public Integer getTertiaryIdentifier() {
        return sno;
    }

    @Override
    public void setTertiaryIdentifier(Integer tertiaryIdentifier) {
        sno = tertiaryIdentifier;
    }
}
