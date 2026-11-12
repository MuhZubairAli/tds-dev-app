package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Water & Sanitation" (one row per household). Field names match {@code SanitationMap}. */
@Table(name = "Sanitation", version = 1)
public class Sanitation extends HouseholdModel {
    @Expose
    public Integer toiletType;

    @Expose
    public Integer wasteDisposal;
}
