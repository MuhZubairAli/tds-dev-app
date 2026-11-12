package pk.gov.pbs.tds_dev.section_fragments;

import java.io.IOException;

import pk.gov.pbs.formbuilder.core.IErrorStatementProvider;
import pk.gov.pbs.formbuilder.core.JsonBasedQuestionnaireMap;
import pk.gov.pbs.formbuilder.core.LabelProvider;
import pk.gov.pbs.formbuilder.core.QuestionnaireManager;
import pk.gov.pbs.formbuilder.core.QuestionnaireMap;
import pk.gov.pbs.formbuilder.models.HouseholdRosterSection;
import pk.gov.pbs.formbuilder.models.pojos.SpinnerItemMember;
import pk.gov.pbs.tds.DefaultQuestionnaireManager;
import pk.gov.pbs.tds.section_fragments.IterativeMemberSectionFragment;
import pk.gov.pbs.tds_dev.ErrorStatements;
import pk.gov.pbs.tds_dev.R;
import pk.gov.pbs.tds_dev.models.MemberTrip;

public class MemberTripsFragment extends IterativeMemberSectionFragment {
    private static final String FORM_ASSET = "trips.json";

    @Override
    protected QuestionnaireMap constructMap() {
        // This section is described in JSON (assets/trips.json), as forms from the ERP portal
        // will be. MemberTripMap is the same form written in Java.
        try {
            return JsonBasedQuestionnaireMap.fromAsset(requireContext(), FORM_ASSET);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read the form " + FORM_ASSET, e);
        }
    }

    @Override
    protected LabelProvider constructLabelProvider() {
        return new LabelProvider(requireContext(), "trips");
    }

    @Override
    protected IErrorStatementProvider constructErrorStatementProvider() {
        return ErrorStatements.getInstance();
    }

    @Override
    protected QuestionnaireManager<?> constructQuestionnaireManager() {
        return new DefaultQuestionnaireManager<>(this, MemberTrip.class);
    }

    @Override
    public SpinnerItemMember.LabelMaker getLabelMakerSpinnerIterations() {
        return model -> {
            MemberTrip trip = (MemberTrip) model;
            String destination = (trip.destination != null) ? trip.destination : "";
            return getString(R.string.demo_trip_label, trip.ino, destination);
        };
    }

    @Override
    protected void specifyLabelPlaceholders() {
        HouseholdRosterSection member = mViewModel.getCurrentMember();
        if (member != null && member.getName() != null) {
            mLabelProvider.addPlaceholder("name", member.getName());
        }
    }
}
