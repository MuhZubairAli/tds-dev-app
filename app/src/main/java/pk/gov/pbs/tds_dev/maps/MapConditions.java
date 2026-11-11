package pk.gov.pbs.tds_dev.maps;

import androidx.annotation.NonNull;

import pk.gov.pbs.formbuilder.core.IQuestionnaireManager;
import pk.gov.pbs.formbuilder.core.Question;
import pk.gov.pbs.formbuilder.utils.ValueStore;

/** Reusable question conditions for the demo maps. */
final class MapConditions {
    /** Code of the "Yes" option in yes/no radio questions. */
    static final int ANSWER_YES = 1;

    private MapConditions() {
    }

    /**
     * The question is asked only if the yes/no question {@code yesNoIndex} was answered "Yes";
     * otherwise it is skipped.
     */
    @NonNull
    static Question.Conditions askOnlyIfYes(@NonNull String yesNoIndex) {
        return new Question.Conditions() {
            @Override
            public String PreCondition(IQuestionnaireManager manager, Question self) {
                return isAnsweredYes(manager, yesNoIndex) ? NO_ERROR : SKIP;
            }

            @Override
            public String PostCondition(IQuestionnaireManager manager, Question self) {
                return NO_ERROR;
            }
        };
    }

    static boolean isAnsweredYes(@NonNull IQuestionnaireManager manager, @NonNull String index) {
        ValueStore[][] answers = manager.getAnswerFrom(index);
        if (answers == null || answers.length == 0 || answers[0] == null
                || answers[0].length == 0 || answers[0][0] == null) {
            return false;
        }
        Integer answer = answers[0][0].tryCastToInt();
        return answer != null && answer == ANSWER_YES;
    }
}
