package interface_adapter.community;

/** Routes the selected feed to the corresponding user action. */
public final class CommunityFeedController {
    public static final String RECOMMENDED = "recommended";

    private final BrowseEventsController browse;
    private final RecommendEventsController recommend;

    public CommunityFeedController(BrowseEventsController browse, RecommendEventsController recommend) {
        this.browse = browse;
        this.recommend = recommend;
    }

    /**
     * Loads a community feed or the signed-in student's personalized feed.
     * @param actor current student
     * @param selection selected feed option
     */
    public void load(String actor, String selection) {
        if (RECOMMENDED.equals(selection)) {
            recommend.execute(actor);
        }
        else {
            browse.execute(actor, selection);
        }
    }
}
