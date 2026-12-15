package pk.gov.pbs.tds_dev.inputs;

import android.text.InputType;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;

import pk.gov.pbs.formbuilder.core.QuestionButtonGroup;
import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.inputs.abstracts.input.GroupInput;
import pk.gov.pbs.formbuilder.inputs.abstracts.input.SingularInput;
import pk.gov.pbs.formbuilder.inputs.grouped.GroupInputDoubleDualKBI;
import pk.gov.pbs.formbuilder.inputs.grouped.GroupInputDualKBI;
import pk.gov.pbs.formbuilder.inputs.grouped.GroupInputKBI2x;
import pk.gov.pbs.formbuilder.inputs.grouped.GroupInputKBI3x;
import pk.gov.pbs.formbuilder.inputs.grouped.GroupInputSPI;
import pk.gov.pbs.formbuilder.inputs.grouped.GroupInputSPI3x;
import pk.gov.pbs.formbuilder.inputs.grouped.grid.GroupInputGridButton;
import pk.gov.pbs.formbuilder.inputs.grouped.grid.GroupInputGridData;
import pk.gov.pbs.formbuilder.inputs.grouped.grid.GroupInputSection;
import pk.gov.pbs.formbuilder.inputs.singular.ButtonInput;
import pk.gov.pbs.formbuilder.inputs.singular.ButtonProgressInput;
import pk.gov.pbs.formbuilder.inputs.singular.DataInput;
import pk.gov.pbs.formbuilder.inputs.singular.SpinnerInput;
import pk.gov.pbs.formbuilder.meta.ColumnCount;
import pk.gov.pbs.formbuilder.models.pojos.DatumIdentifier;
import pk.gov.pbs.formbuilder.utils.ValueStore;
import pk.gov.pbs.formbuilder.validator.RequiredValidator;
import pk.gov.pbs.tds_dev.R;

/**
 * Questions of the section "Inputs": one question for every input of FormBuilder's
 * {@code inputs} package, singular inputs first (S1-S11), then group inputs (G1-G24). Labels:
 * {@code assets/inputs}. The label of each question names the input it shows.
 * <p>
 * Inputs without a fluent builder are created with their constructors. The inputs that
 * collect nothing (data, buttons) come last, so they cannot stop the questions before them.
 */
public class AllInputsMap extends QuestionnaireMap {
    static final String SECTION = "inputs";
    /** Option code that asks for a text ("Other, specify"). */
    private static final int OPTION_OTHER = 4;
    /** Code a button writes into its keyboard input. */
    private static final int DONT_KNOW = 98;
    /** Value the data inputs show. */
    private static final int SHOWN_VALUE = 2;
    private static final int NUMBER = InputType.TYPE_CLASS_NUMBER;

    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        singularInputs(builder);
        groupInputs(builder);
        inputsWithoutAnswers(builder);
    }

    private static void singularInputs(QuestionnaireBuilder builder) throws Exception {
        builder.insertHeader("hSingular");
        builder.kbi("kbi").required().insert();
        builder.rbi("rbi").required().specify(OPTION_OTHER, new DatumIdentifier(SECTION, "rbi")).insert();
        builder.cbi("cbi").columnCount(ColumnCount.DOUBLE).required()
                .specify(OPTION_OTHER, new DatumIdentifier(SECTION, "cbi")).insert();
        builder.si("spi").required().insert();
        builder.householdMembersSI("member").required().insert();
        builder.ai("annex", new DatumIdentifier(AllInputsCodes.COLORS)).required().insert();
        builder.ackbi("ackbi", new DatumIdentifier(SECTION, "ackbi")).required().insert();
        builder.di("date").required().insert();
        builder.insertQuestion(builder.makeRatingInput("rating", labels(builder, "rating", 5),
                new RequiredValidator(), "rating1"));
    }

    private static void groupInputs(QuestionnaireBuilder builder) throws Exception {
        builder.insertHeader("hGroup");
        builder.gi("g1").add(builder.giKBI("gKbi").required()).insert();
        builder.gi("g2").add(builder.giRBI("gRbi").columnCount(ColumnCount.DOUBLE).required()
                .specify(OPTION_OTHER, new DatumIdentifier(SECTION, "gRbi"))).insert();
        builder.gi("g3").add(builder.giCBI("gCbi").columnCount(ColumnCount.TRIPLE).required()).insert();
        builder.gi("g4").add(new GroupInputSPI("gSpi", new RequiredValidator())).insert();
        builder.gi("g5").add(new GroupInputSPI3x("gSpi3", new SpinnerInput[]{
                new SpinnerInput("gSpi3a"), new SpinnerInput("gSpi3b"), new SpinnerInput("gSpi3c")})).insert();
        builder.gi("g6").add(builder.giDI("gDate").required()).insert();
        builder.gi("g7").add(builder.giAI("gAnnex", AllInputsCodes.COLORS).required()).insert();
        builder.gi("g8").add(builder.giACKBI("gAckbi", new DatumIdentifier(SECTION, "gAckbi")).required()).insert();
        builder.gi("g9").add(builder.prepareGI_BtnKBI("gBtnKbi", NUMBER, new RequiredValidator(),
                (button, input, which) -> {
                    input.setAnswer(new ValueStore(DONT_KNOW));
                    input.syncViewAndData();
                })).insert();
        builder.gi("g10").add(builder.prepareGI_CKBI("gCkbi")).insert();
        builder.gi("g11").add(builder.prepareGI_CKBI_SPI("gCkbiSpi", NUMBER,
                new ArrayList<>(Arrays.asList(labels(builder, "gCkbiSpi", 3))), null)).insert();
        builder.gi("g12").add(new GroupInputDualKBI("gDual", NUMBER, new RequiredValidator())).insert();
        builder.gi("g13").add(new GroupInputDoubleDualKBI("gDDual", NUMBER, new RequiredValidator())).insert();
        builder.gi("g14").add(new GroupInputKBI2x("gKbi2x", NUMBER)).insert();
        builder.gi("g15").add(new GroupInputKBI3x("gKbi3x", NUMBER)).insert();
        builder.gi("g16").add(builder.prepareGI_RatingBar("gRating", new RequiredValidator(),
                labels(builder, "gRating", 3))).insert();
        builder.gi("g17").add(builder.giChecked("gChecked")
                .add(builder.giKBI("gCheckedQty").inputType(NUMBER).required())).insert();
        // each option shows its own sub-inputs: 1 = a number and a radio, 2 and 3 = a text, 4 = nothing
        builder.gi("g18").add(builder.giRadioChecked("gRadioChecked").columnCount(ColumnCount.DOUBLE).required()
                .option(1, builder.giKBI("gRadioCheckedQty").inputType(NUMBER).required(),
                        builder.giRBI("gRadioCheckedCare").columnCount(ColumnCount.DOUBLE).required())
                .option(new int[]{2, 3}, builder.giKBI("gRadioCheckedWhy").required())).insert();
        builder.gi("g19").add(builder.prepareGI_CheckedExpenditureKBI4x("gExp4", NUMBER, null)).insert();
        builder.gi("g20").add(builder.prepareGI_CheckedExpenditureKBI8x("gExp8", NUMBER, null)).insert();
        builder.gi("g21").add(builder.giGridKBI("gGrid", ColumnCount.DOUBLE, NUMBER).range(1, 4)).insert();
        builder.gi("g22").add(new GroupInputSection("gSection", new GroupInput[]{
                builder.giKBI("gSectionName").required().prepare(),
                builder.giRBI("gSectionSex").columnCount(ColumnCount.DOUBLE).required().prepare()})).insert();
    }

    private static void inputsWithoutAnswers(QuestionnaireBuilder builder) throws Exception {
        builder.insertHeader("hNoAnswer");
        builder.dataInput("data").add(new DataInput("data", new ValueStore(SHOWN_VALUE))).insert();
        builder.gi("g23").add(new GroupInputGridData("gGridData", ColumnCount.DOUBLE, new SingularInput[]{
                new DataInput("gGridDataA", new ValueStore(SHOWN_VALUE)),
                new DataInput("gGridDataB", new ValueStore(SHOWN_VALUE))})).insert();
        builder.gi("g24").add(new GroupInputGridButton("gGridButton", ColumnCount.DOUBLE, new ButtonInput[]{
                new ButtonInput("gGridButtonA", AllInputsMap::showClicked),
                new ButtonInput("gGridButtonB", AllInputsMap::showClicked)}, null)).insert();
        builder.insertQuestion(new QuestionButtonGroup("buttons", new ButtonInput[]{
                new ButtonInput("btnPlain", AllInputsMap::showClicked),
                new ButtonProgressInput("btnProgress", AllInputsMap::showClicked)}));
    }

    /** Labels {@code <index>_1} to {@code <index>_<count>}. */
    @NonNull
    private static String[] labels(QuestionnaireBuilder builder, String index, int count) {
        String[] labels = new String[count];
        for (int i = 0; i < count; i++) {
            labels[i] = builder.getLabel(index + "_" + (i + 1));
        }
        return labels;
    }

    private static void showClicked(View button) {
        Toast.makeText(button.getContext(), R.string.demo_button_clicked, Toast.LENGTH_SHORT).show();
    }
}
