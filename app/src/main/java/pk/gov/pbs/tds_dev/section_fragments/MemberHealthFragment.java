package pk.gov.pbs.tds_dev.section_fragments;

import pk.gov.pbs.formbuilder.core.IErrorStatementProvider;
import pk.gov.pbs.formbuilder.core.LabelProvider;
import pk.gov.pbs.formbuilder.core.QuestionnaireManager;
import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.models.HouseholdRosterSection;
import pk.gov.pbs.tds.DefaultQuestionnaireManager;
import pk.gov.pbs.tds.section_fragments.MemberSectionFragment;
import pk.gov.pbs.tds_dev.ErrorStatements;
import pk.gov.pbs.tds_dev.maps.MemberHealthMap;
import pk.gov.pbs.tds_dev.models.MemberHealth;

public class MemberHealthFragment extends MemberSectionFragment {
    @Override
    protected QuestionnaireMap constructMap() {
        return new MemberHealthMap();
    }

    @Override
    protected LabelProvider constructLabelProvider() {
        return new LabelProvider(requireContext(), "health");
    }

    @Override
    protected IErrorStatementProvider constructErrorStatementProvider() {
        return ErrorStatements.getInstance();
    }

    @Override
    protected QuestionnaireManager<?> constructQuestionnaireManager() {
        return new DefaultQuestionnaireManager<>(this, MemberHealth.class);
    }

    @Override
    protected void specifyLabelPlaceholders() {
        HouseholdRosterSection member = mViewModel.getCurrentMember();
        if (member != null && member.getName() != null) {
            mLabelProvider.addPlaceholder("name", member.getName());
        }
    }
}
