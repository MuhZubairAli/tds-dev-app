package pk.gov.pbs.tds_dev.extra;

import android.text.InputType;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Questions of the section "Remarks". Labels: {@code assets/remarks}. */
public class RemarksMap extends QuestionnaireMap {
    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.kbi("remarks").inputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                .required().insert();
    }
}
