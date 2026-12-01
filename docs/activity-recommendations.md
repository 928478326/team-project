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

Each activity has one published community and a start time. The event earns interest points when the student selected that community. Its start earns availability points inside a stated Toronto weekly free interval, including the start of the interval and excluding its end. The student's latest explicit survey priority can give one of those verified matches an extra ten points. Events carry no structured course, format, goal or location match, so those factors contribute zero. The shared ranker adds the student's recent topic history. When scores tie, the student's saved likes and passes on introduction cards decide the order by community. Remaining ties use the stable event ID. The detail panel gives the matching facts or a short topic-history explanation. Feedback text and individual visits stay private.

Only recommendation rows shown in the foreground viewport generate impressions. Redrawing a visible row reuses its delivery ID. A deliberate mouse or keyboard selection can earn a view after ten active seconds in event details. Automatic reselection after refresh earns no view. Joining writes through the existing atomic seat reservation.

## Clean Architecture

```mermaid
classDiagram
    direction LR
    CommunityEventsView --> CommunityFeedController
    CommunityFeedController --> BrowseEventsController : browse
    CommunityFeedController --> RecommendEventsController : recommended
    BrowseEventsController --> BrowseEventsInputBoundary
    BrowseEventsInputBoundary <|.. BrowseEventsInteractor
    BrowseEventsInteractor --> BrowseEventsOutputBoundary
    BrowseEventsOutputBoundary <|.. BrowseEventsPresenter
    RecommendEventsController --> RecommendEventsInputBoundary
    RecommendEventsInputBoundary <|.. RecommendEventsInteractor
    RecommendEventsInteractor --> Event : check start and seats
    RecommendEventsInteractor --> RecommendEventsDataAccessInterface
    RecommendEventsDataAccessInterface <|.. SqliteEventDataAccess
    RecommendEventsInteractor --> EventRanking
    EventRanking <|.. PreferenceEventRanking
    PreferenceEventRanking --> ActivityPreferencesGateway
    ActivityPreferencesGateway <|.. ActivityPreferencesStore
    PreferenceEventRanking --> ActivityRanking
    ActivityRanking <|.. ActivityRankingAdapter
    ActivityRankingAdapter --> RankCandidatesInputBoundary
    RankCandidatesInputBoundary <|.. RankCandidatesInteractor
    RankCandidatesInteractor --> TopicAffinity
    RecommendEventsInteractor --> RecommendEventsOutputBoundary
    RecommendEventsOutputBoundary <|.. RecommendEventsPresenter
    RecommendEventsPresenter --> CommunityEventsViewModel
    BrowseEventsPresenter --> CommunityEventsViewModel
    CommunityEventsView ..> CommunityEventsViewModel : observes
```

**Single responsibility.** The feed controller selects one action. Browse Events validates the community and orders events by start time and ID. Recommend Events owns eligibility. Its ranking policy reads the student's preferences once and combines verified match facts with shared scores. The recommendation presenter formats the reasons.

**Dependency inversion.** The use case declares its event, preference and scoring ports. The composition root selects the persistence adapter and the adapter to the shared ranking algorithm. A failed recommendation request leaves ordinary browsing available.

## Demo and verification

Run `mvn -Dtest=ActivityRecommendationsFeatureTest test` to reproduce the before/after table. Run `mvn -Dtest=IntroductionActivityFeedTest test` to see a saved introduction like reorder a tied pair after restart. The activity walkthrough opens the normal Swing Community screen, selects the recommendation filter, joins the third event, and reopens the same SQLite file in a new session. It checks the new order, the on-screen explanation and a second account's results.

Run `mvn -Dtest=ActivityPreferencesTest,BrowseEventsInteractorTest,RecommendEventsInteractorTest,PersonalActivityRankingTest,ActivityTableTrackingTest test` for the weekly-time boundary, survey focus, full and started events, deliberate selections and SQLite impression counts while scrolling a clipped table. The [shared scoring policy](shared-recommendation-core.md) specifies the decay and weights.
