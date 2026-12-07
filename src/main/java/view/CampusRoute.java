package view;

/** Destinations in reading order; siblings share one primary navigation button. */
enum CampusRoute {
    TODAY("today", "Today", "Today on campus"),
    EVENTS("community_events", "Activities", "Community activities"),
    CREATE("create_event", "Activities", "Publish an activity"),
    ADD_PEOPLE("add_people", "Find people", "Recommended people"),
    PEOPLE("course_match", ADD_PEOPLE, "Course buddies"),
    COURSES("schedule", PEOPLE, "Courses & free time"),
    CALENDAR("calendar", "My plans", "Calendar"),
    CLASS_TIMES("class_times", CALENDAR, "Course times"),
    MESSAGES("messages", "Messages", "Messages"),
    PROFILE("profile_and_recommend", "Profile", "My profile"),
    INTRO("introductions", PROFILE, "Introductions");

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
