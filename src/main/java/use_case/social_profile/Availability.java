package use_case.social_profile;

import java.util.Locale;

import entity.WeeklyTimes;

/** Private weekly Toronto-time availability and preferred meeting place. */
public final class Availability {
    private static final int PLACE_LIMIT = 120;
    private final String times;
    private final String place;

    public Availability(String times, String place) {
        this.times = times.strip().toUpperCase(Locale.ROOT);
        this.place = place.strip();
    }

    /**
     * Accepts one optional weekly interval per line.
     * @throws IllegalArgumentException if a submitted value fails validation
     */
    public void validate() {
        if (place.length() > PLACE_LIMIT) {
            throw new IllegalArgumentException("Shorten the weekly schedule or location.");
        }
        WeeklyTimes.validate(times);
    }

    public String getTimes() {
        return times;
    }

    public String getPlace() {
        return place;
    }
}
