# Find a campus community

As a student, I want to find communities that match my interests and the topics I explore so I can decide which group's events to browse next.

Open **Community → Find communities**, pick a row and choose **Browse events**. The event feed opens with that community selected. The directory includes accessible communities even when they have no events. The current campus catalogue is public to every signed-in student.

## What changes after browsing

The automated SQLite example starts with an account that has no stored interests or history. These are its first two rows. A new student using the app selects at least one interest during sign-up, so their first directory already reflects that choice.

| When the student opens the directory | First | Second |
| --- | --- | --- |
| On day one, before any visits | Chill | Food |
| After reading Food and Study for ten active seconds each | Food | Study |
| On day two, after reopening the database and leaving Sports in a background window | Food | Study |
| After a second foreground visit to Study | Study | Food |

A selected community interest earns 20 points. Choosing similar interests in the latest explicit meetup survey adds 10 when the topic actually matches. Communities have no course enrolment, meeting time, activity format or location of their own. Those factors contribute zero across the directory. The shared ranker uses the student's own topic history and resolves ties by community ID. The rows explain a declared interest, relevant topic activity, or eligibility in the public catalogue. Visit dates, counts and individual survey answers stay private. [Scoring policy](shared-recommendation-core.md)

## Run the demonstration

With Java 11 and Maven, launch a temporary seeded campus.

```sh
mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=app.Main -Dexec.args=--demo
```

Sign in as `gracie` with `pass1234`.

Open **Community → Find communities** and follow a suggestion to its events. To see a change after one visit, compare two communities with the same declared-interest status and no prior activity. Open the lower-ranked community and read its feed for ten seconds in the focused window. **Find communities** reloads the order. For a persistent account, launch with `-Dexec.args=--sqlite` and sign in from the same working directory on each launch.

Replay the two-day example immediately using a temporary SQLite database. The test drives the Community tab buttons and table, advances two Toronto dates and supplies controlled foreground time to the production dwell controller. It also verifies the saved order on a third launch.

```sh
mvn -Dtest=CommunityDirectoryFlowTest test
```

The viewport test uses a Swing table, a controlled foreground state and a SQLite database. Scrolling records newly visible communities. Returning to previously visible rows preserves the impression count.

```sh
mvn -Dtest=CommunityDirectoryExposureTest test
```

## Use-case walkthrough

```mermaid
sequenceDiagram
    actor Student
    participant V as CommunityDirectoryView
    participant C as CommunityDirectoryController
    participant I as CommunitySuggestionsInteractor
    participant G as CommunityCatalogGateway
    participant R as RankCandidatesInputBoundary
    participant P as CommunityDirectoryPresenter
    Student->>V: Find communities
    V->>C: Refresh for signed-in account
    C->>I: Load eligible suggestions
    I->>G: Read accessible catalogue and explicit choices
    I-->>C: Return verified topic and focus matches
    C->>R: Rank eligible community IDs
    R->>P: Present sorted IDs and explanation evidence
    P-->>V: Publish rows to the view model
    Student->>V: Browse events for the selected community
    V-->>Student: Show the existing filtered event feed
```

The community use case owns the eligibility and topic projection. Its gateway exposes only the catalogue and the requesting account's declared choices. The controller connects that use case to the shared ranking boundary, so each interactor depends on its own ports. Separate Swing adapters observe which ranked rows enter the viewport and how long the selected community stays active. SQLite and the in-memory campus use the same controller and presenter.

```mermaid
classDiagram
    CommunityDirectoryView --> CommunityDirectoryController
    CommunityDirectoryView --> ViewModel : observes directory state
    CommunityDirectoryController --> CommunitySuggestionsInputBoundary
    CommunitySuggestionsInputBoundary <|.. CommunitySuggestionsInteractor
    CommunitySuggestionsInteractor --> CommunityCatalogGateway
    CommunityCatalogGateway <|.. CommunityCatalogStore
    CommunitySuggestionsInteractor --> Community : checks topic
    CommunityDirectoryController --> RankCandidatesInputBoundary
    RankCandidatesInputBoundary <|.. RankCandidatesInteractor
    RankCandidatesInteractor --> TopicAffinity
    RankCandidatesInteractor --> RankCandidatesOutputBoundary
    CommunityDirectoryPresenter ..> RankCandidatesOutputBoundary : supplies per-request presenter
    CommunityDirectoryPresenter --> ViewModel : publishes directory state
```
