package pk.gov.pbs.tds_dev.inputs;

import java.io.IOException;

import pk.gov.pbs.formbuilder.core.JsonBasedQuestionnaireMap;
import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.tds_dev.extra.ExtraHouseholdFragment;

/** Section "Inputs": one question for every input of FormBuilder (see {@code assets/inputs.json}). */
public class AllInputsFragment extends ExtraHouseholdFragment<AllInputs> {
    private static final String FORM_ASSET = "inputs.json";

    public AllInputsFragment() {
        super(AllInputsMap.SECTION, AllInputs.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        // the annex questions of this section read the colours list
        AllInputsCodes.ensureLoaded(requireActivity().getApplication());
        try {
            return JsonBasedQuestionnaireMap.fromAsset(requireContext(), FORM_ASSET);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read the form " + FORM_ASSET, e);
        }
    }
}
