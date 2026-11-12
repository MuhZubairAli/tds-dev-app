package pk.gov.pbs.tds_dev.extra;

import androidx.annotation.NonNull;

import pk.gov.pbs.formbuilder.core.IErrorStatementProvider;
import pk.gov.pbs.formbuilder.core.LabelProvider;
import pk.gov.pbs.formbuilder.core.QuestionnaireManager;
import pk.gov.pbs.tds.DefaultQuestionnaireManager;
import pk.gov.pbs.tds.models.HouseholdModel;
import pk.gov.pbs.tds.section_fragments.HouseholdSectionFragment;
import pk.gov.pbs.tds_dev.ErrorStatements;

/**
 * Base of the small household sections in this package. They have one or two questions each
 * and exist only to test the UI with a high number of sections.
 * <p>
 * A section gives its label file (in assets) and its model here, and its map in
 * {@code constructMap()}.
 */
public abstract class ExtraHouseholdFragment<T extends HouseholdModel> extends HouseholdSectionFragment {
    private final String mLabelFile;
    private final Class<T> mModel;

    protected ExtraHouseholdFragment(@NonNull String labelFile, @NonNull Class<T> model) {
        mLabelFile = labelFile;
        mModel = model;
    }

    @Override
    protected LabelProvider constructLabelProvider() {
        return new LabelProvider(requireContext(), mLabelFile);
    }

    @Override
    protected IErrorStatementProvider constructErrorStatementProvider() {
        return ErrorStatements.getInstance();
    }

    @Override
    protected QuestionnaireManager<?> constructQuestionnaireManager() {
        return new DefaultQuestionnaireManager<>(this, mModel);
    }

    @Override
    protected void specifyLabelPlaceholders() {
        // the labels of these sections have no placeholders
    }
}
