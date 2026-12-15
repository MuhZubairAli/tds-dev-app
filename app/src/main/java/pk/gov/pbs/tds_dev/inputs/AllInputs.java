package pk.gov.pbs.tds_dev.inputs;

import com.google.gson.annotations.Expose;

import pk.gov.pbs.database.schema.generator.annotations.Table;
import pk.gov.pbs.tds.models.HouseholdModel;

/**
 * Section "Inputs" (one row per household): one question for every input of FormBuilder's
 * {@code inputs} package. Plain storage model; the field names are the ones the inputs write
 * (see {@link AllInputsMap}).
 */
@Table(name = "AllInputs", version = 2)
public class AllInputs extends HouseholdModel {
    // ---- singular inputs ----
    /** KeyboardInput. */
    @Expose
    public String kbi;

    /** RadioInput; option 4 is a SpecifiableRadioInput, its text is {@code __rbi}. */
    @Expose
    public Integer rbi;

    @Expose
    public String __rbi;

    /** CheckInput, one field per box; box 4 is a SpecifiableCheckInput, its text is {@code __cbi4}. */
    @Expose
    public Integer cbi1;

    @Expose
    public Integer cbi2;

    @Expose
    public Integer cbi3;

    @Expose
    public Integer cbi4;

    @Expose
    public String __cbi4;

    /** SpinnerInput. */
    @Expose
    public Integer spi;

    /** HouseholdMembersSpinnerInput: serial number of the member. */
    @Expose
    public Integer member;

    /** AnnexInput: code and description. */
    @Expose
    public String annex;

    @Expose
    public String annex_desc;

    /** AutoCompleteKeyboardInput: text and the id of the suggestion it matched. */
    @Expose
    public String ackbi;

    @Expose
    public String __ackbi;

    /** DateInput: day, month, year. */
    @Expose
    public Integer datea;

    @Expose
    public Integer dateb;

    @Expose
    public Integer datec;

    /** RatingBarInput. */
    @Expose
    public Float rating1;

    /** DataInput (read only; the input writes the value it shows). */
    @Expose
    public Integer data;

    // ---- group inputs ----
    @Expose
    public String gKbi;

    @Expose
    public Integer gRbi;

    @Expose
    public String __gRbi;

    @Expose
    public Integer gCbi1;

    @Expose
    public Integer gCbi2;

    @Expose
    public Integer gCbi3;

    @Expose
    public Integer gSpi;

    @Expose
    public Integer gSpi3a;

    @Expose
    public Integer gSpi3b;

    @Expose
    public Integer gSpi3c;

    @Expose
    public Integer gDatea;

    @Expose
    public Integer gDateb;

    @Expose
    public Integer gDatec;

    @Expose
    public String gAnnex;

    @Expose
    public String gAnnex_desc;

    @Expose
    public String gAckbi;

    @Expose
    public String __gAckbi;

    @Expose
    public Integer gBtnKbi;

    @Expose
    public Integer gCkbia;

    @Expose
    public Integer gCkbib;

    @Expose
    public String gCkbic;

    @Expose
    public Integer gCkbiSpia;

    @Expose
    public Integer gCkbiSpib;

    @Expose
    public Integer gCkbiSpic;

    @Expose
    public String gCkbiSpid;

    @Expose
    public Integer gDuala;

    @Expose
    public Integer gDualb;

    @Expose
    public Integer gDDuala1;

    @Expose
    public Integer gDDuala2;

    @Expose
    public Integer gDDualb1;

    @Expose
    public Integer gDDualb2;

    @Expose
    public Integer gKbi2xa;

    @Expose
    public Integer gKbi2xb;

    @Expose
    public Integer gKbi3xa;

    @Expose
    public Integer gKbi3xb;

    @Expose
    public Integer gKbi3xc;

    @Expose
    public Float gRating;

    @Expose
    public Integer gChecked;

    @Expose
    public Integer gCheckedQty;

    @Expose
    public Integer gRadioChecked;

    /** Option 1 of gRadioChecked. */
    @Expose
    public Integer gRadioCheckedQty;

    /** Option 1 of gRadioChecked. */
    @Expose
    public Integer gRadioCheckedCare;

    /** Options 2 and 3 of gRadioChecked. */
    @Expose
    public String gRadioCheckedWhy;

    /** GroupInputChecked with SGExpenditureKBI4x: ticked, the four amounts, the code shown ({@code a}). */
    @Expose
    public Integer gExp4;

    @Expose
    public String gExp4a;

    @Expose
    public Integer gExp41;

    @Expose
    public Integer gExp42;

    @Expose
    public Integer gExp43;

    @Expose
    public Integer gExp44;

    /** GroupInputChecked with SGExpenditureKBI8x. */
    @Expose
    public Integer gExp8;

    @Expose
    public Double gExp81;

    @Expose
    public Integer gExp82;

    @Expose
    public Double gExp83;

    @Expose
    public Integer gExp84;

    @Expose
    public Double gExp85;

    @Expose
    public Integer gExp86;

    @Expose
    public Double gExp87;

    @Expose
    public Integer gExp88;

    @Expose
    public Integer gGrid1;

    @Expose
    public Integer gGrid2;

    @Expose
    public Integer gGrid3;

    @Expose
    public Integer gGrid4;

    @Expose
    public String gSectionName;

    @Expose
    public Integer gSectionSex;

    @Expose
    public Integer gGridDataA;

    @Expose
    public Integer gGridDataB;
}
