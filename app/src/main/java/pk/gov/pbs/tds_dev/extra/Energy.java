package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Energy" (one row per household). Field names match {@code EnergyMap}. */
@Table(name = "Energy", version = 1)
public class Energy extends HouseholdModel {
    @Expose
    public Integer lighting;

    @Expose
    public Integer supplyHours;
}
