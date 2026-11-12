package pk.gov.pbs.tds_dev.extra;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/** Section "Assets" (one row per household). Field names match {@code AssetsMap}. */
@Table(name = "HouseholdAssets", version = 1)
public class HouseholdAssets extends HouseholdModel {
    /** 1 = yes, 2 = no. */
    @Expose
    public Integer vehicle;

    @Expose
    public Integer mobilePhones;
}
