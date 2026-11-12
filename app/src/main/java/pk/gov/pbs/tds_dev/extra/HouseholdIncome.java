package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Income" (one row per household). Field names match {@code IncomeMap}. */
@Table(name = "HouseholdIncome", version = 1)
public class HouseholdIncome extends HouseholdModel {
    @Expose
    public Integer mainSource;

    @Expose
    public Integer earners;
}
