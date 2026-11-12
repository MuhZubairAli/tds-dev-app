package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Agriculture" (one row per household). Field names match {@code AgricultureMap}. */
@Table(name = "Agriculture", version = 1)
public class Agriculture extends HouseholdModel {
    /** 1 = yes, 2 = no. */
    @Expose
    public Integer ownsLand;

    @Expose
    public Integer livestock;
}
