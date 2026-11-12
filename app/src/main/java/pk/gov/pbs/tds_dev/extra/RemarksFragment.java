package pk.gov.pbs.tds_dev.extra;

import pk.gov.pbs.formbuilder.core.QuestionnaireMap;

/** Section "Remarks": a remark about the interview. */
public class RemarksFragment extends ExtraHouseholdFragment<Remarks> {
    public RemarksFragment() {
        super("remarks", Remarks.class);
    }

    @Override
    protected QuestionnaireMap constructMap() {
        return new RemarksMap();
    }
}
