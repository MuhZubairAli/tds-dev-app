package pk.gov.pbs.tds_dev;

import androidx.annotation.NonNull;

import java.io.IOException;

import pk.gov.pbs.formbuilder.core.IErrorStatementProvider;
import pk.gov.pbs.tds.CustomApplicationBase;
import pk.gov.pbs.tds.survey.JsonMetaManifest;
import pk.gov.pbs.tds.util.MetaManifestBase;
import pk.gov.pbs.tds_dev.inputs.AllInputsCodes;

public class CustomApplication extends CustomApplicationBase {
    /** The survey file in assets that describes every section (docs/plans/JSON_SECTIONS.md). */
    static final String SURVEY_ASSET = "survey.json";

    private JsonMetaManifest mManifest;

    @Override
    public void onCreate() {
        super.onCreate();
        // the code list of the Inputs annex questions (S6, G7); only the Java Inputs fragment loaded it before
        AllInputsCodes.ensureLoaded(this);
    }

    /** Read once; a broken survey file stops the app at start with every problem listed. */
    @Override
    protected synchronized MetaManifestBase _getMetaManifest() {
        if (mManifest == null) {
            try {
                mManifest = JsonMetaManifest.fromAsset(this, SURVEY_ASSET);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read the survey file " + SURVEY_ASSET, e);
            }
        }
        return mManifest;
    }

    @NonNull
    @Override
    protected IErrorStatementProvider _getErrorStatementProvider() {
        return ErrorStatements.getInstance();
    }

    @Override
    protected boolean _isTrainingMode() {
        return BuildConfig.TRAINING_MODE;
    }

    @Override
    protected boolean _isDebugBuild() {
        return BuildConfig.DEBUG;
    }

    @Override
    protected String _getApplicationVersion() {
        return "v1.0.0";
    }

    @Override
    protected int _getApplicationVersionCode() {
        return 1000;
    }
}
