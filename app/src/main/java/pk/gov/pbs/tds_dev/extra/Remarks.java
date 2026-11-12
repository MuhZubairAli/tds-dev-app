package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Remarks" (one row per household). Field names match {@code RemarksMap}. */
@Table(name = "Remarks", version = 1)
public class Remarks extends HouseholdModel {
    @Expose
    public String remarks;
}
