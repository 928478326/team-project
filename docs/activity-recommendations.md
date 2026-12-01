# Recommended activities

**Student story.** I want to find an event I can still join that fits my interests, free time or recent activities.

Open **Community → Recommended for you**, select an event to read its explanation, then choose **Join event**. The feed includes future events in listed communities with a free seat that the student has yet to reserve. A successful reservation removes the event from the feed. **All communities** and individual community filters retain chronological browsing.

| Before joining a study event | After signing in again |
| --- | --- |
| 1. Game night | 1. Study hall |
| 2. Study hall | 2. Game night |
| 3. Register for review | The registration is saved and the remaining study event rises. |

These three events have equal start times and seats. A fresh account has no declared match and initially sees the stable event-ID order. An independent account retains that original order.

## What determines the order

Each activity has one published community and a start time. The event earns interest points when the student selected that community. Its start earns availability points inside a stated Toronto weekly free interval, including the start of the interval and excluding its end. The student's latest explicit survey priority can give one of those verified matches an extra ten points. Events carry no structured course, format, goal or location match, so those factors contribute zero. The shared ranker adds the student's recent topic history. The detail panel gives the matching facts or a short topic-history explanation. Feedback text and individual visits stay private.

Only recommendation rows shown in the foreground viewport generate impressions. Redrawing a visible row reuses its delivery ID. A deliberate mouse or keyboard selection can earn a view after ten active seconds in event details. Automatic reselection after refresh earns no view. Joining writes through the existing atomic seat reservation.

## Clean Architecture

```mermaid
classDiagram
    direction LR
    CommunityEventsView --> BrowseEventsController : selected filter
    BrowseEventsController --> BrowseEventsInputBoundary : directory
    BrowseEventsController --> RecommendActivitiesInputBoundary : recommended
    BrowseEventsInputBoundary <|.. BrowseEventsInteractor
    RecommendActivitiesInputBoundary <|.. RecommendActivitiesInteractor
    BrowseEventsInteractor --> EventCatalog : order by start and ID
    RecommendActivitiesInteractor --> EventCatalog : select joinable events
    EventCatalog --> EventCatalogGateway
    EventCatalog --> Event : start and capacity
    EventCatalogGateway <|.. SqliteEventDataAccess
    RecommendActivitiesInteractor --> ActivityPreferencesGateway
    ActivityPreferencesGateway <|.. ActivityPreferencesStore
    RecommendActivitiesInteractor --> ActivityRanking
    ActivityRanking <|.. ActivityRankingAdapter
    ActivityRankingAdapter --> RankCandidatesInputBoundary
    RankCandidatesInputBoundary <|.. RankCandidatesInteractor
    RankCandidatesInteractor --> TopicAffinity : recent activity
    BrowseEventsInteractor --> BrowseEventsOutputBoundary
    BrowseEventsOutputBoundary <|.. BrowseEventsPresenter
    RecommendActivitiesInteractor --> RecommendActivitiesOutputBoundary
    RecommendActivitiesOutputBoundary <|.. ActivityRecommendationsPresenter
    ActivityRecommendationsPresenter --> BrowseEventsPresenter : formatted reasons and ordered rows
    BrowseEventsPresenter --> CommunityEventsViewModel
    CommunityEventsView ..> CommunityEventsViewModel : observes
```

**Single responsibility.** The controller routes the selected filter. Ordinary browsing validates the community and sorts all matching events by start time and ID. The recommendation interactor filters joinable events, reads one preference snapshot and requests their ranked order. The recommendation presenter formats the reasons. Both paths use the same event catalog and table.

**Dependency inversion.** The recommendation use case defines the preference and ranking ports. The composition root supplies a storage adapter and an adapter to the shared ranking boundary. Changing the scoring policy requires no change to the browse interactor or Swing view. A ranking outage leaves chronological browsing available.

## Demo and verification

Run `mvn -Dtest=ActivityRecommendationsFeatureTest test` to reproduce the before/after table. The test opens the normal Swing Community screen, selects the recommendation filter, joins the third event, and reopens the same SQLite file in a new session. It checks the new order, the on-screen explanation and a second account's results.

Run `mvn -Dtest=ActivityPreferencesTest,BrowseEventsInteractorTest,RecommendActivitiesInteractorTest,ActivityTableTrackingTest test` for the weekly-time boundary, survey focus, full and started events, deliberate selections and SQLite impression counts while scrolling a clipped table. The [shared scoring policy](shared-recommendation-core.md) specifies the decay and weights.
