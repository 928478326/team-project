package data_access.social;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import data_access.demo.DemoStudent;
import entity.MeetupRanking;

/** Installs the presentation account's initial inbox using the same mutual-like records as discovery. */
public final class DemoConversations {
    private DemoConversations() {
    }

    /**
     * Connects only installed sample identities that allow matching.
     * @param rows active setup transaction
     * @param samples sample identities present in this campus
     */
    public static void install(SocialRows rows, Set<DemoStudent> samples) {
        final String actor = DemoStudent.HENRY.id();
        if (samples.contains(DemoStudent.HENRY)) {
            final Instant now = Instant.now();
            final var history = new MeetupRanking(actor, rows.meetupSignals(actor), now);
            for (DemoStudent student : List.of(DemoStudent.GRACIE, DemoStudent.JAMES, DemoStudent.HERRY)) {
                final String peer = student.id();
                if (samples.contains(student) && rows.entry("matches", actor, peer) == null
                        && IntroductionStore.permitsPair(rows, actor, peer, history)) {
                    IntroductionStore.recordChoice(rows, actor, peer, true, now);
                    IntroductionStore.recordChoice(rows, peer, actor, true, now);
                }
            }
        }
    }
}
