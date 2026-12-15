package pk.gov.pbs.tds_dev.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import pk.gov.pbs.database.schema.generator.annotations.NotNull;
import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.database.schema.generator.annotations.Unique;
import pk.gov.pbs.formbuilder.models.QuaternaryModel;
import pk.gov.pbs.formbuilder.models.annotations.PrimaryIdentifier;
import pk.gov.pbs.formbuilder.models.annotations.QuaternaryIdentifier;
import pk.gov.pbs.formbuilder.models.annotations.SecondaryIdentifier;
import pk.gov.pbs.formbuilder.models.annotations.TertiaryIdentifier;
import pk.gov.pbs.tds.CustomApplicationBase;

/** Trips made by a member (several rows per member). Field names match {@code MemberTripMap}. */
// version bumped when columns were added (onUpgrade recreates the tables)
@Table(name = "MemberTrip", version = 3) // 3: stay, stay_cost, stay_relation (2026-12-15)
public class MemberTrip extends QuaternaryModel {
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

    @NotNull
    @Expose
    @Unique
    @QuaternaryIdentifier
    @SerializedName("INo")
    public Integer ino;

    @Expose
    public String destination;

    @Expose
    public Integer purpose;

    @Expose
    public Integer transport;

    @Expose
    public Integer nights;

    @Expose
    public Integer companions;

    @Expose
    public Integer cost;

    @Expose
    public Integer satisfaction;

    @Expose
    public Integer stay;

    @Expose
    public Integer stay_cost;

    @Expose
    public String stay_relation;

    public MemberTrip() {
        super();
        operatorId = CustomApplicationBase.getUsername();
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

    @Override
    public Integer getQuaternaryIdentifier() {
        return ino;
    }

    @Override
    public void setQuaternaryIdentifier(Integer quaternaryIdentifier) {
        ino = quaternaryIdentifier;
    }
}
