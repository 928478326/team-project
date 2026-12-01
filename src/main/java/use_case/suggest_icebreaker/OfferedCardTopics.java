package use_case.suggest_icebreaker;

import java.util.List;

/** Loads approved topic codes from a still-permitted introduction. */
@FunctionalInterface
public interface OfferedCardTopics {
    /**
     * Reads current shared evidence, rejecting withdrawn or closed introductions.
     * @param actor signed-in student
     * @param peer offered student
     * @return public topic codes
     */
    List<String> read(String actor, String peer);
}
