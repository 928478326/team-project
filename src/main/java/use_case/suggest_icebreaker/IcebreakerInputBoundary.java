package use_case.suggest_icebreaker;

import java.util.List;

/** Suggests an opening question for an introduction. */
public interface IcebreakerInputBoundary {
    /**
     * Selects a question that the student may use to start a conversation.
     * @param reasonCodes broad reasons for the current introduction
     * @return a locally written question
     */
    String suggest(List<String> reasonCodes);
}
