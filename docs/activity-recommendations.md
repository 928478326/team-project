# Recommended activities

**Student story.** I want to find an event I can still join that fits my interests, free time or recent activities.

Open **Today → For you** for your first pick, or **Activities → For you** for up to three joinable activities. Select a card to read its match reasons. The rest of the catalog follows in chronological order. **All activities** opens the chronological feed. After joining, the activity stays in the catalog with a **You're going** status. Community and date filters also apply to booked and full activities.

### Optional intent for activities, communities and people

Enter a goal such as “I want a weekly beginner practice group” and choose **Match with Gemini**. The same goal applies to **Today → For you**, **Activities → For you**, **Find communities**, and **Find people** for this sign-in. Clear the field and apply again to return to local ranking. The three introduction cards reserved at sign-in continue to follow the eligible roster and rotation rules.

The application immediately displays eligible candidates ordered by the existing rule score. With `CAMPUSBUDDY_LLM_API_KEY` configured and a goal supplied, the first twelve can change places. Gemini receives the goal and numbered public descriptions. For activities these are titles and descriptions, for communities they are samples of up to three upcoming public activities, and for people they are the matching goals and public bios of students who chose **Public card + buddy matching**. The app leaves account ID fields, photos, schedules, messages and feedback records out of the request. Personal details in a bio can still identify its author.

Java combines the local rule score (scaled by the category maximum of 70, 50 or 100 respectively) and the semantic rating with equal weight. A rating from 1 to 5 maps to 0, 25, 50, 75 or 100. A supported rating includes a reason and an exact quote from the candidate text. Abstentions and unsupported quotes keep the original local score. Ties preserve local order and items beyond the shortlist keep their positions. Missing credentials, timeout and an invalid batch leave the local result available.

| Before joining a study event | After signing in again |
| --- | --- |
| 1. Game night | 1. Study hall |
| 2. Study hall | 2. Game night |
| 3. Register for review | 3. Register for review (You're going) |

The automated example uses the local ranking and three events with equal start times and seats. Its account has no matching interest or availability, so the first order follows the event IDs. A second account with the same starting preferences retains that order.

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

**Team responsibilities.** James (Evier-C) owns the community and event workflows, including browsing, publishing and joining. Gracie connected the shared ranking algorithm to activity recommendations. The Activities feed combines these recommendations with the catalog. [James’s Track B PR #6](https://github.com/928478326/team-project/pull/6)

**Single responsibility.** The ranking policy reads the student's preferences once and scores the eligible events. The recommendation presenter adds a reason to each personalized row. A Swing observer records visible recommendations and clears personal details when the account changes.

**Dependency inversion.** The use case declares its event, preference and scoring ports. The composition root selects the persistence adapter and the adapter to the shared ranking algorithm. A failed recommendation request leaves ordinary browsing available.

## Demo and verification

To show the change using only the app, start with a fresh SQLite campus and create a student account. Select **chill** as the required interest and leave weekly free time blank.

1. Open **Activities** and look for the **For you** labels in the default feed.
2. Use **+ New activity** to create two Food and two Study events with distinct titles. Give all four the same future Toronto start time and leave their capacity at four.
3. Join a featured event and return to the list. It appears once, marked **You're going**. Open another featured event to see its match reasons.
4. Sign out and sign in as another student. Their own preferences, attendance and history determine the picks they see.

Run `mvn -Dtest=ActivityRecommendationsFeatureTest test` to reproduce the before/after table. The walkthrough opens Activities, joins the third event, and reopens the same SQLite file in a new session. Run `mvn -Dtest=GeminiIntentRatingGatewayTest test` to exercise online ordering and invalid responses against a local HTTP fixture.

Run `mvn -Dtest=ActivityPreferencesTest,BrowseEventsInteractorTest,RecommendEventsInteractorTest,PersonalActivityRankingTest,ActivityTableTrackingTest test` for the weekly-time boundary, survey focus, full and started events, deliberate selections and SQLite impression counts while scrolling a clipped table. The [shared scoring policy](shared-recommendation-core.md) specifies the decay and weights.
