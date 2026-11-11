package pk.gov.pbs.tds_dev;

import pk.gov.pbs.tds.CustomApplicationBase;
import pk.gov.pbs.tds.util.MetaManifestBase;

public class CustomApplication extends CustomApplicationBase {
    @Override
    protected MetaManifestBase _getMetaManifest() {
        return MetaManifest.getInstance();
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
