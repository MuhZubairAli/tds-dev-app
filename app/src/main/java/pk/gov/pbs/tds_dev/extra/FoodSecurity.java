package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Food Security" (one row per household). Field names match {@code FoodSecurityMap}. */
@Table(name = "FoodSecurity", version = 1)
public class FoodSecurity extends HouseholdModel {
    @Expose
    public Integer mealsPerDay;

    /** 1 = yes, 2 = no. */
    @Expose
    public Integer skippedMeals;
}
