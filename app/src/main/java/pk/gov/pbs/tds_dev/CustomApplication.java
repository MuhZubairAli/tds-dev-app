package pk.gov.pbs.tds_dev;

import android.content.SharedPreferences;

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

    /** Versions of the demo form; the index is stored (see {@link #_selectFormVersion(int)}). */
    private static final String[] FORM_VERSIONS = {"JSON form (survey.json)", "Java form (classes)"};
    private static final int FORM_VERSION_JSON = 0;
    private static final int FORM_VERSION_JAVA = 1;
    private static final String PREFERENCES = "form_version";
    private static final String KEY_FORM_VERSION = "version";

    private JsonMetaManifest mJsonManifest;

    @Override
    public void onCreate() {
        super.onCreate();
        // the code list of the Inputs annex questions (S6, G7); only the Java Inputs fragment loaded it before
        AllInputsCodes.ensureLoaded(this);
    }

    /** The version chosen at "Open Demo Enumeration Form" (JSON until one is chosen). */
    @Override
    protected MetaManifestBase _getMetaManifest() {
        if (formVersions().getInt(KEY_FORM_VERSION, FORM_VERSION_JSON) == FORM_VERSION_JAVA) {
            return MetaManifest.getInstance();
        }
        return jsonManifest();
    }

    @NonNull
    @Override
    protected String[] _getFormVersions() {
        return FORM_VERSIONS.clone();
    }

    /** Stored, so a section that Android restores after a restart of the app gets the same version. */
    @Override
    protected void _selectFormVersion(int index) {
        formVersions().edit().putInt(KEY_FORM_VERSION, index).apply();
    }

    private SharedPreferences formVersions() {
        return getSharedPreferences(PREFERENCES, MODE_PRIVATE);
    }

    /** Read once; a broken survey file stops the app with every problem listed. */
    private synchronized JsonMetaManifest jsonManifest() {
        if (mJsonManifest == null) {
            try {
                mJsonManifest = JsonMetaManifest.fromAsset(this, SURVEY_ASSET);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read the survey file " + SURVEY_ASSET, e);
            }
        }
        return mJsonManifest;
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
