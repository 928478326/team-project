# Buddy introductions

**Student story.** I want to meet students who enjoy compatible activities and want an introduction. My experience with a buddy should inform my next suggestions. Either of us can decline.

At sign-in, students who opted into matching receive three photo cards when enough eligible students are available. Unseen students come first, followed by the least recently shown students awaiting a decision. The deck shows one public profile and, when available, a preference both students chose in their questionnaires. The full-profile button opens that same reserved introduction. Two likes open a conversation.

## How an introduction is chosen

The ranker compares the fraction of the viewer’s declared interests and courses covered by the candidate and checks whether their free times overlap. Coverage is the fraction of the viewer’s declared choices shared by the candidate. Meeting compatibility divides ten points equally among matching goals, formats, preferred place and a positive confirmed experience with this specific buddy. A positive experience requires the viewer’s latest explicit response to give four or five stars and say they would meet again. Its 2.5 points decay from the survey submission with a 30-day half-life, leaving 1.25 points after 30 days. Future positive answers earn zero. Refusals never decay.

The shared ranker also considers activity in the candidate's declared communities and awards the survey-focus bonus only for a verified match. A student who lists only gaming shares all their interests with a student who lists gaming and food. In reverse, the same pair shares half the viewer's interests. The viewer’s own positive experience can further distinguish the two scores. The card explains a current public preference shared by both people. Survey answers, notes, schedules, locations, and activity records stay out of that explanation.

A pass from either account or a current explicit “No” in either direction excludes the pair. An ambiguous legacy rating cannot reopen it. The gateway checks eligibility before ranking, before displaying the card or its gallery, and in the transaction that saves a decision. Course Match uses the same pairwise consent check for its own list. A reserved card earns an impression only once it is visible in the focused deck.

## Demonstrate the conversation starter

1. Start a fresh temporary campus with `app.Main --demo` and sign in as `henry` with `pass1234`. On Gracie's card click **Suggest an opener** and read the question. Click **Right / Like** for Gracie and pass the other cards.
2. Log out and sign in as `gracie` with the demo password `pass1234` in the same running app. Ask for a question on Henry's card, select and copy the text, then like Henry and finish the remaining cards.
3. Open **Messages**, select Henry, paste or type the question and click **Send**. Sign back in as Henry to read it. Students choose what to send. Restarting the temporary campus starts a fresh deck. Use SQLite to keep the conversation across launches.

The button works without an API key. When `CAMPUSBUDDY_LLM_API_KEY` is configured, Gemini receives only eligible category IDs for shared coursework, interests, meetup format or availability. The app chooses a local question when the service is unavailable. Before displaying the answer it rechecks the signed-in account, current offer, both students' consent and the shared categories. Changing cards clears the suggestion.

## Clean Architecture

```mermaid
classDiagram
    SocialSession --> DiscoveryPresenter : observes deck
    DiscoveryDeck --> SocialController : open and decide
    SocialController --> DiscoveryInputBoundary
    DiscoveryInputBoundary <|.. DiscoveryInteractor
    DiscoveryInteractor --> DiscoveryOutputBoundary
    DiscoveryOutputBoundary <|.. DiscoveryPresenter
    DiscoveryPresenter --|> ViewModel
    DiscoveryInteractor --> DiscoveryDataAccessInterface
    DiscoveryDataAccessInterface <|.. IntroductionStore
    IntroductionStore --> SocialTransactions
    SocialTransactions <|.. SqliteSocialTables
    IntroductionStore --> DiscoverySignals : directional factors
    DiscoverySignals --> MatchFactors
    IntroductionStore --> MeetupRanking : refusal and feedback
    IntroductionStore --> BuddyRanking : injected strategy
    BuddyDiscoveryFeature ..> BuddyRanking : supplies implementation
    BuddyDiscoveryFeature ..> RankCandidatesInteractor : creates for this snapshot
    RankCandidatesInputBoundary <|.. RankCandidatesInteractor
    RankCandidatesInteractor --> BehaviorHistoryGateway : transaction snapshot
    RankCandidatesInteractor --> RankCandidatesOutputBoundary
    RankCandidatesOutputBoundary <|.. BuddyRankingPresenter
```

The ranker depends on a history query supplied by the active transaction (dependency inversion). The same ranking use case serves every recommendation surface, while the buddy entities own directional compatibility and refusal rules (single responsibility). The reservation gateway injects the ranking strategy and commits the round with its offered profile IDs. The shared visibility controller records a displayed candidate independently of reservation and scoring.

## Demonstration

Run `mvn -Dtest=BuddyIntroductionFlowTest,MeetupRankingTest test` on a graphical desktop. The Swing test signs in against a reopened SQLite database. A viewer who signed up for sports sees Zoe’s sports card ahead of Alice’s otherwise comparable card. The hidden frame records zero impressions. Showing Zoe records one. Zoe then declines from another database connection. Clicking **Right / Like** advances to Alice without creating a like for Zoe.

A second sign-in example gives Zoe a positive rating from the viewer. Zoe comes first for that viewer. When Zoe signs in, her own deck keeps Alice first. The persistence tests also verify that a refused candidate never reaches the ranker, a closed card cannot open in the gallery, and revoking matching closes a previously reserved decision.

Open **Today → View introductions** or **Profile → Introductions → Continue introductions** to use the deck in the main window. Returning to the deck rechecks the offered card.
