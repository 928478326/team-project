# Shared recommendation scoring

**Student story.** I want future suggestions to reflect the activities I choose and my recent experience, including before I have filled out a survey.

A surface supplies an eligible pool of candidates. The use case takes one snapshot of the signed-in student's activity, scores each candidate and delivers ordered IDs, scores and an indication of whether the student’s activity contributed above baseline. A presenter can explain a match to the student without receiving raw browsing or meeting records. Ties use the stable candidate ID. One account's browsing stays private to that account.

## Inputs and weights

| Input | Initial policy |
| --- | --- |
| Declared interests, shared coursework, and compatible availability | Up to 20 points each. The caller supplies each verified match strength from 0 to 1. |
| Activity format, goals and location | A combined match strength worth up to 10 points. |
| Most recent explicit survey focus | 10 points when a verified feature matches the user's chosen focus. Other, no preference and missing answers earn zero. |
| History in any of the candidate's distinct communities | Up to 20 points, including a neutral starting value of 10. |
| A card actually shown | One exposure per account, surface, delivery and candidate. Zero ranking points. |

A deliberate event or community visit adds 0.25 evidence units after 10 active seconds and decays with a seven-day half-life. A registration adds 3 units at the time of signup. An explicit confirmation by the student that they met a buddy adds 5 at the event's start time, once the confirmation has been submitted. Both actions decay with a 30-day half-life. A confirmed meeting replaces the registration and event views. A registration replaces views of that event. Repeated event views earn at most one credit per event per Toronto day. Independent community visits count once per community and Toronto day. A missed meetup, a peer's answer and legacy ratings without an attendance question cannot confirm attendance. A low rating of a buddy carries no dislike of the whole community.

For each remaining observation, weight = initial units × 2^(−age in days / half-life). Add the strong weights across matching communities to obtain S and the browsing weights to obtain V. The history points are the smaller of 20 and `10 + 10 × S / (1 + S) + min(2, V)`. This bounds the influence of browsing at two points even across many communities. One fresh registration yields 17.5 history points for that topic. A single fresh qualified visit yields 10.25. Future observations are ignored. Registrations and survey answers have the existing database's millisecond precision. Each editable survey stores its current answer, so an earlier answer overwritten by an edit cannot be reconstructed for offline replay.

## Clean Architecture

```mermaid
classDiagram
    ImpressionInputBoundary <|.. RecordImpressionInteractor
    RecordImpressionInteractor --> ImpressionGateway
    ImpressionGateway <|.. ImpressionStore
    RecommendationTracking --> ActiveDwellController
    RecommendationExposure --> VisibleImpressionController
    VisibleImpressionController --> ImpressionInputBoundary
    ActiveDwellController --> QualifiedViewInputBoundary
    QualifiedViewInputBoundary <|.. RecordViewInteractor
    RecordViewInteractor --> QualifiedViewGateway
    QualifiedViewGateway <|.. BehaviorHistoryStore
    RankCandidatesInputBoundary <|.. RankCandidatesInteractor
    RankCandidatesInteractor --> RankCandidatesOutputBoundary
    RankCandidatesInteractor --> BehaviorHistoryGateway
    BehaviorHistoryGateway <|.. BehaviorHistoryStore
    RankCandidatesInteractor --> TopicAffinity
    RankCandidatesInteractor --> MatchFactors
    BehaviorHistoryStore --> SocialTransactions
    SocialTransactions <|.. SqliteSocialTables
    SocialTransactions <|.. MemorySocialTables
```

- **Entities.** `TopicAffinity` owns stage selection, decay and topic aggregation. `MatchFactors` owns the score budget. Both run with plain Java and a supplied scoring instant.
- **Use cases.** `RankCandidatesInteractor` reads through its gateway and sends ordered results to an output boundary. `RecordViewInteractor` creates a Command for one qualified visit with a fixed account, subject and timestamp. Retrying it retains the original day. Separate input and storage interfaces let each caller depend only on what it uses (interface segregation).
- **Interface adapter.** `ActiveDwellController` measures foreground reading with a monotonic clock. Losing focus, logging out or a long gap between timer samples prevents idle time from counting. UI wiring calls the open methods only for deliberate selections.
- **External adapters and composition.** `RecommendationHistoryFeature` connects the same use cases to SQLite or the in-memory campus. Storage details implement inward-facing interfaces (dependency inversion). The impression recorder uses a separate store so a large volume of impressions does not change a score.

The Swing bindings observe the focused window, signed-in account and visible component. Each screen supplies the candidate IDs visible in its viewport. Scrolling within the same delivery records each card once. Closing a detail ends its visit. The event and community screens call the same dwell controller through these bindings.

The weights are an initial product choice. The tests establish the score calculation, bounds and ordering. A campus pilot with consenting participants would be needed to measure whether these weights improve outcomes.

## Three integration PRs

| PR | Inputs and behavior specific to its screen | Acceptance example |
| --- | --- | --- |
| Activities | Select open events with capacity that the student has yet to join. Derive topic and time matches from the event. | Across two launches, recent study registrations move an otherwise equal study event ahead of another event. |
| Buddies | Check current bilateral consent and explicit refusals before ranking, display and decision. Derive directional scores from shareable features and the student's own relevant buddy feedback. | Two students can have different directional scores. An explicit refusal always closes the introduction, even with strong shared interests. |
| Communities | Use accessible communities and their topics. Use a consistent neutral value across candidates for dimensions the surface cannot observe. | Two days of active browsing shift closely matched communities, while an unattended background tab has no effect. |

The composition root gives each screen its own presenter and a ranking input boundary. A screen controller may call both its own input boundary and this shared boundary, keeping the scenario interactors independent. Use `RecommendationHistoryFeature.ranker(presenter)` to get the boundary. Build a map of candidate IDs to `CandidateInput` and call `execute`. Pass only candidates visible and eligible for the current account. Call `impressions().recordShown(...)` when a card actually becomes visible, reusing its delivery ID across redraws. A caller that needs retries can capture the original display with `prepareShown(...)` and replay that command. Bind the dwell controller to a one-second heartbeat and deliberate navigation. Forward changes to the signed-in account, foreground visibility and genuine input. Explain matches with shareable facts; keep raw interaction history inside the backend.

Run `mvn -Dtest=RecommendationHistoryFeatureTest test` to replay a qualified visit, reopen SQLite and see registration change the winner through the production boundaries. The screen PRs will each add their Swing before/after example, use-case diagram, presenter and end-to-end test, following the [course presentation template](quercus-project-requirements/03_Templates_and_Attachments.md#2-final-project-presentation-template-presentation-template-2026pptx-file-id-46149397-16-slides).

The course checks run with `mvn clean verify checkstyle:check` on Java 11 and `mvn -Dcheckstyle.version=14.0.0 checkstyle:check` and `14.1.0` on Java 21. Verification includes the dependency-rule test and the zero-missed-lines gate for each entity and use-case package. [Project rubric](quercus-project-requirements/02_Project_Rubrics_2026.md)

For a pilot, compare the current ranking, adding only registration and confirmation, and finally adding qualified browsing. Use recorded impressions as the denominator for actual meetings per 100 introductions. Check reported willingness to meet again alongside survey response rate. These initial weights should be tested against outcomes.
