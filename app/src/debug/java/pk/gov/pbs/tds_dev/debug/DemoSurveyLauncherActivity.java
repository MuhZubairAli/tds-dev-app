package pk.gov.pbs.tds_dev.debug;

import android.app.Activity;
import android.os.Bundle;

import pk.gov.pbs.formbuilder.models.FormContext;
import pk.gov.pbs.tds.section_fragments.SectionLauncher;

/**
 * Debug builds only: opens the survey for a fixed demo household, skipping assignments and
 * the form listing. Not part of release builds (lives in src/debug).
 */
public class DemoSurveyLauncherActivity extends Activity {
    private static final String DEMO_PCODE = "9999999";
    private static final int DEMO_HHNO = 12;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startActivity(SectionLauncher.createIntent(this, new FormContext(DEMO_PCODE, DEMO_HHNO, 0)));
        finish();
    }
}
