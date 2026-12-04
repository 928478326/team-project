# Recommended activities

**Student story.** I want to find an event I can still join that fits my interests, free time or recent activities.

Open **Community → Recommended for you**, select an event to read its explanation, then choose **Join event**. The feed includes future events in listed communities with a free seat that the student has yet to reserve. A successful reservation removes the event from the feed. **All communities** and individual community filters retain chronological browsing.

| Before joining a study event | After signing in again |
| --- | --- |
| 1. Game night | 1. Study hall |
| 2. Study hall | 2. Game night |
| 3. Register for review | The registration is saved and the remaining study event rises. |

The automated example uses three events with equal start times and seats. Its account has no matching interest or availability, so the first order follows the event IDs. A second account with the same starting preferences retains that order.

## What determines the order

Each activity has one published community and a start time. The event earns interest points when the student selected that community. Its start earns availability points inside a stated Toronto weekly free interval, including the start of the interval and excluding its end. The student's latest explicit survey priority can give one of those verified matches an extra ten points. Events carry no structured course, format, goal or location match, so those factors contribute zero. The shared ranker adds the student's recent topic history. Equal scores use the stable event ID. The detail panel gives the matching facts or a short topic-history explanation. Feedback text and individual visits stay private.

Only recommendation rows shown in the foreground viewport generate impressions. Redrawing a visible row reuses its delivery ID. A deliberate mouse or keyboard selection can earn a view after ten active seconds in event details. Automatic reselection after refresh earns no view. Joining writes through the existing atomic seat reservation.

## Clean Architecture

```mermaid
classDiagram
    direction LR
    CommunityEventsView --> CommunityFeedController
    CommunityFeedController --> RecommendEventsController : recommended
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
    CommunityEventsView ..> CommunityEventsViewModel : observes
```

**Team responsibilities.** James (Evier-C) owns the community and event workflows, including browsing, publishing and joining. Gracie connects the shared ranking algorithm to the existing Recommended for you entry point. The activity use case supplies eligible events, and the existing Community table displays the results. [James’s Track B PR #6](https://github.com/928478326/team-project/pull/6)

**Single responsibility.** The ranking policy reads the student's preferences once and scores the eligible events. The recommendation presenter adds a reason to each personalized row. A Swing observer records visible recommendations and clears personal details when the account changes.

**Dependency inversion.** The use case declares its event, preference and scoring ports. The composition root selects the persistence adapter and the adapter to the shared ranking algorithm. A failed recommendation request leaves ordinary browsing available.

## Demo and verification

To show the change using only the app, start with an empty SQLite campus and create a student account. Select **chill** as the required interest and leave weekly free time blank.

1. Open **Community → Recommended for you**. The empty feed says “No joinable activities right now.”
2. Use **Publish event** to create two Food and two Study events with distinct titles. Give all four the same future Toronto start time and leave their capacity at four.
3. Note the first recommended event’s community. Select an event from the other community and choose **Join event**. The reservation confirmation appears, the joined row disappears, and the remaining event from that community moves to the top. Select it to read “This activity fits topics you have explored.”
4. Sign out and sign in again to see the saved order. A second fresh account with the same preferences sees all four events in their original order.

Run `mvn -Dtest=ActivityRecommendationsFeatureTest test` to reproduce the before/after table. Run `mvn -Dtest=IntroductionActivityFeedTest test` to verify that tied events keep their order after a profile like and a restart with legacy weights. The activity walkthrough opens the normal Swing Community screen, selects the recommendation filter, joins the third event, and reopens the same SQLite file in a new session. It checks the new order, the on-screen explanation and a second account's results.

Run `mvn -Dtest=ActivityPreferencesTest,BrowseEventsInteractorTest,RecommendEventsInteractorTest,PersonalActivityRankingTest,ActivityTableTrackingTest test` for the weekly-time boundary, survey focus, full and started events, deliberate selections and SQLite impression counts while scrolling a clipped table. The [shared scoring policy](shared-recommendation-core.md) specifies the decay and weights.
