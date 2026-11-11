package pk.gov.pbs.tds_dev.models;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;

import pk.gov.pbs.tds.models.MemberModel;

/** Member health (one row per member). Field names match {@code MemberHealthMap}. */
// version bumped when columns were added (onUpgrade recreates the tables)
@Table(name = "MemberHealth", version = 2)
public class MemberHealth extends MemberModel {
    @Expose
    public Integer healthStatus;

    /** 1 = yes, 2 = no. */
    @Expose
    public Integer chronicIllness;

    /** Asked only when {@code chronicIllness} is 1. */
    @Expose
    public Integer illnessType;

    @Expose
    public Integer doctorVisits;

    @Expose
    public Integer hospitalized;

    @Expose
    public Integer hospitalNights;

    @Expose
    public Integer smokes;

    @Expose
    public Integer disability;
}
