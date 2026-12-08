package interface_adapter.community_directory;

import java.util.List;

/** One account's directory rows in display order, or a message explaining why none are available. */
public final class CommunityDirectoryState {
    public static final String REFINED = "refinedCommunities";
    private final String actor;
    private final List<Row> rows;
    private final String message;

    CommunityDirectoryState(String actor, List<Row> rows, String message) {
        this.actor = actor;
        this.rows = List.copyOf(rows);
        this.message = message;
    }

    public String getActor() {
        return actor;
    }

    public List<Row> getRows() {
        return rows;
    }

    public String getMessage() {
        return message;
    }

    /** Only public topic information and a shareable interest match reach a displayed card. */
    public static final class Row {
        private final String id;
        private final String name;
        private final String reason;

        Row(String id, String name, String reason) {
            this.id = id;
            this.name = name;
            this.reason = reason;
        }

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getReason() {
            return reason;
        }
    }
}
