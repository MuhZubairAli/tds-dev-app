package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Migration" (one row per household). Field names match {@code MigrationMap}. */
@Table(name = "Migration", version = 1)
public class Migration extends HouseholdModel {
    /** 1 = yes, 2 = no. */
    @Expose
    public Integer movedAway;

    @Expose
    public Integer movedCount;
}
