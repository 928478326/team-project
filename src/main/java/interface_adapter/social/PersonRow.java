package interface_adapter.social;

import use_case.discover_people.RecommendedPerson;
import use_case.intent_ranking.IntentOption;

/** Public display fields for one row in Find people. */
public final class PersonRow {
    private final RecommendedPerson person;

    private final String reason;

    PersonRow(RecommendedPerson person) {
        this(person, "");
    }

    PersonRow(RecommendedPerson person, String reason) {
        this.reason = reason;
        this.person = person;
    }

    IntentOption<PersonRow> option() {
        return new IntentOption<>(this, person.getPoints(), person.getEvidence());
    }

    public String getReason() {
        return reason;
    }

    boolean stillMatches(RecommendedPerson fresh) {
        return person.getId().equals(fresh.getId()) && person.getEvidence().equals(fresh.getEvidence());
    }

    public String getId() {
        return person.getId();
    }

    public String getName() {
        return person.getName();
    }

    public String getBio() {
        return person.getBio();
    }

    public String getSharedInterest() {
        return person.getSharedInterest();
    }
}
