package pk.gov.pbs.tds_dev.inputs;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.tds_dev.extra.ExtraHouseholdFragment;

/** Section "Inputs": one question for every input of FormBuilder (see {@link AllInputsMap}). */
public class AllInputsFragment extends ExtraHouseholdFragment<AllInputs> {
    public AllInputsFragment() {
        super(AllInputsMap.SECTION, AllInputs.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        // the annex questions of this section read the colours list
        AllInputsCodes.ensureLoaded(requireActivity().getApplication());
        return new AllInputsMap();
    }
}
