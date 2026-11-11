package pk.gov.pbs.tds_dev.section_fragments;

import pk.gov.pbs.formbuilder.core.IErrorStatementProvider;
import pk.gov.pbs.formbuilder.core.LabelProvider;
import pk.gov.pbs.formbuilder.core.QuestionnaireManager;
import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.tds.DefaultQuestionnaireManager;
import pk.gov.pbs.tds.section_fragments.RosterSectionFragment;
import pk.gov.pbs.tds_dev.ErrorStatements;
import pk.gov.pbs.tds_dev.maps.RosterMap;
import pk.gov.pbs.tds_dev.models.HouseholdRoster;

public class RosterFragment extends RosterSectionFragment {
    @Override
    protected QuestionnaireMap constructMap() {
        return new RosterMap();
    }

    @Override
    protected LabelProvider constructLabelProvider() {
        return new LabelProvider(requireContext(), "roster");
    }

    @Override
    protected IErrorStatementProvider constructErrorStatementProvider() {
        return ErrorStatements.getInstance();
    }

    @Override
    protected QuestionnaireManager<?> constructQuestionnaireManager() {
        return new DefaultQuestionnaireManager<>(this, HouseholdRoster.class);
    }

    @Override
    protected void specifyLabelPlaceholders() {
        // {:name} in later questions is the answer to "name"
        mQuestionnaireManager.addLabelPlaceholder("name", "name");
    }
}
