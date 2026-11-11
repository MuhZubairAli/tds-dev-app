package pk.gov.pbs.tds_dev.models;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;

import pk.gov.pbs.tds.models.HouseholdModel;

/**
 * Housing conditions (one row per household). Field names match {@code HousingConditionMap};
 * {@code facility1..4} hold the checkbox answers of question {@code facility}.
 */
// version bumped when columns were added (onUpgrade recreates the tables)
@Table(name = "HousingCondition", version = 2)
public class HousingCondition extends HouseholdModel {
    @Expose
    public Integer dwellingType;

    @Expose
    public Integer rooms;

    @Expose
    public Integer drinkingWater;

    @Expose
    public Integer ownership;

    @Expose
    public Integer roofMaterial;

    @Expose
    public Integer cookingFuel;

    @Expose
    public Integer toilets;

    @Expose
    public Integer facility1;

    @Expose
    public Integer facility2;

    @Expose
    public Integer facility3;

    @Expose
    public Integer facility4;
}
