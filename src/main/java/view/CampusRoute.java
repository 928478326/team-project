package view;

/** Destinations in reading order; siblings share one primary navigation button. */
enum CampusRoute {
    TODAY("today", "Today", "Today on campus"),
    EVENTS("community_events", "Activities", "Community activities"),
    CREATE("create_event", "Activities", "Publish an activity"),
    PEOPLE("course_match", "Find people", "Course buddies"),
    INTRO("introductions", "Find people", "Introductions"),
    UPCOMING("upcoming", "My plans", "Upcoming"),
    CALENDAR("calendar", UPCOMING, "Calendar"),
    COURSES("schedule", UPCOMING, "Courses & free time"),
    RATINGS("buddy_rating", UPCOMING, "Meetup feedback"),
    MESSAGES("messages", "Messages", "Messages"),
    PROFILE("profile_and_recommend", "Profile", "My profile");

    private final String key;
    private final String group;
    private final String title;

    CampusRoute(String key, String group, String title) {
        this.key = key;
        this.group = group;
        this.title = title;
    }

    CampusRoute(String key, CampusRoute parent, String title) {
        this(key, parent.group, title);
    }

    String key() {
        return key;
    }

    String group() {
        return group;
    }

    String title() {
        return title;
    }
}
