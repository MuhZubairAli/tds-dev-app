package pk.gov.pbs.tds_dev.section_fragments;

import pk.gov.pbs.formbuilder.core.IErrorStatementProvider;
import pk.gov.pbs.formbuilder.core.LabelProvider;
import pk.gov.pbs.formbuilder.core.QuestionnaireManager;
import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.tds.DefaultQuestionnaireManager;
import pk.gov.pbs.tds.section_fragments.HouseholdSectionFragment;
import pk.gov.pbs.tds_dev.ErrorStatements;
import pk.gov.pbs.tds_dev.maps.HousingConditionMap;
import pk.gov.pbs.tds_dev.models.HousingCondition;

public class HousingConditionFragment extends HouseholdSectionFragment {
    @Override
    protected QuestionnaireMap constructMap() {
        return new HousingConditionMap();
    }

    @Override
    protected LabelProvider constructLabelProvider() {
        return new LabelProvider(requireContext(), "housing");
    }

    @Override
    protected IErrorStatementProvider constructErrorStatementProvider() {
        return ErrorStatements.getInstance();
    }

    @Override
    protected QuestionnaireManager<?> constructQuestionnaireManager() {
        return new DefaultQuestionnaireManager<>(this, HousingCondition.class);
    }

    @Override
    protected void specifyLabelPlaceholders() {
        // housing labels have no placeholders
    }
}
