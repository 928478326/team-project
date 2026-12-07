package interface_adapter.social;

import use_case.discover_people.RecommendedPerson;

/** Public display fields for one row in Find people. */
public final class PersonRow {
    private final RecommendedPerson person;

    PersonRow(RecommendedPerson person) {
        this.person = person;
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
