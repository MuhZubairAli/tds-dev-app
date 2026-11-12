package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Questions of the section "Water & Sanitation". Labels: {@code assets/sanitation}. */
public class SanitationMap extends QuestionnaireMap {
    @Override
    protected void initQuestions(QuestionnaireBuilder builder) throws Exception {
        builder.rbi("toiletType").required().insert();
        builder.rbi("wasteDisposal").required().insert();
    }
}
