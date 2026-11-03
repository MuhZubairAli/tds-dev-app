package pk.gov.pbs.tds_dev;

import pk.gov.pbs.tds.util.ErrorStatementsBase;

public class ErrorStatements extends ErrorStatementsBase {
    private static ErrorStatements instance;

    private ErrorStatements(){
        super();
    }

    public static ErrorStatements getInstance() {
        if (instance == null)
            instance = new ErrorStatements();
        return instance;
    }

    @Override
    protected void initStatements() throws Exception {
        super.initStatements();
    }
}
