# CampusBuddy

CampusBuddy is a Java Swing app for University of Toronto students to find people to study with or join for campus activities.

## Desktop navigation

| Destination | What you can do |
| --- | --- |
| Today | Open your next joined activity or a recommendation. Check today's saved free time and pending feedback. |
| Activities | Browse the two-column photo feed, filter by community and date, open an organizer's card, and join. Use **+ New activity** to publish a general activity or start with the study-table template. |
| Find people | Find classmates by course, lecture or tutorial. Open **Courses & free time** to edit your schedule and availability. |
| My plans | Review upcoming activities, open the monthly calendar, export an ICS file, or revisit meetup feedback. |
| Messages | Reopen a mutual match and continue your conversation. |
| Profile | Edit the public card, matching preferences, contact sharing and private account details. Under **Introductions**, resume the remaining cards from this sign-in. Use **Logout** to switch accounts. |

![Today with real in-memory demo activities](docs/images/today-desktop.png)

[Activity discovery feed](docs/images/activities-desktop.png). Cards use bundled, AI-generated category covers.

## Track A MVP — student accounts

**Use case lead:** Gracie (@graceliu369).

**User story:** As a student sharing a computer, I want to create my own account, sign out when I leave, and return to the same account on my next visit.

| Use case | What the student does | Result |
| --- | --- | --- |
| Sign up | From the account screen, enter a new username and the same password twice. | A new account opens its required matching questionnaire with the username as its display name. A taken name, a blank or short password, or mismatched entries leave the form open. |
| Log out | From the signed-in screen, select **Logout**. | The account screen returns. The next student must enter their own credentials. |
| Log in | From the account screen, enter an existing username and password. | Valid credentials open that student's account. Incorrect credentials leave the student signed out. |

## Track B MVP — community events and personal calendar

**Use case lead:** Lufeng Cheng.

**User story:** As a UofT student, I want to find small activities in the communities I care about, join the ones I like, and see everything I've joined on a monthly calendar with Ontario holidays, so that I can meet people without double-booking myself.

| Use case | What the student does | Result |
| --- | --- | --- |
| Browse events | Open **Activities** and select a community chip, or choose **Explore** for all communities. | Choose **Any date** to list upcoming and past events by start time, with the organizer, spots taken out of the limit, and whether the student has joined. |
| Publish an event | Open **+ New activity** and fill in the form: community, title, optional description, maximum number of people (1–100), and a start time in Toronto time. | The event appears in the list for everyone. A missing title, an invalid limit, or a start time that is not in the future keeps the form as typed and explains what to fix. The organizer is not added automatically. |
| Join an event | Select an event and choose **Join event**. | The student takes one spot. Joining again changes nothing. An event that is full or has already started cannot be joined, even if two students try for the last spot at the same moment. |
| View my calendar | Open **My plans → Calendar** and move between months. | Every joined event appears on its day in Toronto time, together with Ontario public holidays. |
| Export my calendar | In **My plans → Calendar**, choose **Export month to .ics...** and pick a file. | The month's joined events are saved as a calendar file that Google Calendar and Apple Calendar can import. |

**External API:** [Nager.Date](https://date.nager.at/) public holidays (`GET /api/v3/PublicHolidays/{year}/CA`). CampusBuddy keeps only holidays observed in Ontario. If the API cannot be reached, the calendar still opens without holidays.

To try Track B with the demo data, run `app.Main` with the program argument `--dev-user=gracie` (any seeded user works: `james`, `herry`, `gracie`, `henry`, `alex`).

Students can also open **Community → Find communities**, select a suggested community and browse its events. [Community directory walkthrough and two-day demo](docs/community-recommendations.md)

## Run the account demo

Use Java 11 and Maven. From an IDE, run `app.Main` with the program argument `--sqlite`. With Maven, run:

```sh
mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=app.Main -Dexec.args=--sqlite
```

Register a new account, log out, close the app, and run it again from the same directory. Log in with the original password. Accounts are saved in `data/campusbuddy.db`. A normal launch opens this same database. Use `--demo` for the temporary seeded campus or `--dev-user=henry` to enter it already signed in.

Run `mvn clean verify` for the tests, including the architecture dependency check. The coverage report is generated at `target/site/jacoco/index.html`.

## Post-meetup buddy ratings

**MVP lead** — Gracie (@graceliu369).

As a student, I want to record how a meetup went and whether I would meet that buddy again, so my past experience can inform future buddy matches.

| Use case | What the student sees |
| --- | --- |
| Find a buddy to rate | Open **My plans → Meetup feedback** after meeting a buddy. Select their name and the shared event, then click **Finish meetup** to open that survey. Each buddy at the event has a separate row. |
| Rate or update a meetup | Rate this meetup (1–5), choose what matters for your next match, and indicate whether you would meet this buddy again (Yes / Not sure / No). Select a saved response to edit it. |

### Try the ratings demo

Every introduction round uses the student's profile and recent activity. After a confirmed meetup, a verified match to their latest survey priority earns ten extra points. A positive rating of that buddy carries more weight when recent. An explicit refusal from either person closes the introduction. **Other** and **No preference** clear the previous priority. Custom text and private notes stay in Ratings. [Buddy scoring and demo](docs/buddy-introductions.md)

For example, a student who likes gaming sees another gamer first. After choosing **Overlapping free time**, a new buddy who is free at the same time can appear ahead of a gamer whose schedule does not overlap.

For a quick walkthrough, run `app.Main --dev-user=gracie`. Open **My plans → Meetup feedback**, and select Alex or Henry at **Post-Midterm Hotpot Hangout**.

To demonstrate persistence with a fresh SQLite database, start in the project root with Java 11, Maven and the `sqlite3` command available. Run these commands in one shell and keep it open for the walkthrough.

```sh
project_dir="$PWD"
demo_dir="$(mktemp -d)"
cd "$demo_dir"
run_demo() {
    mvn -f "$project_dir/pom.xml" compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
        -Dexec.mainClass=app.Main -Dexec.args=--sqlite
}
run_demo
```

1. Register `gracie`, complete the matching profile, and log out. Register `henry`, complete the matching profile, then close the app.
2. Load the shared Robarts study meetup by running `sqlite3 data/campusbuddy.db < "$project_dir/demo/rating-meetup.sql"`.
3. Run `run_demo` again. Log in as `gracie`, open **My plans → Meetup feedback**, and select `henry` at **Robarts study meetup**. Click **Finish meetup**, answer the three questions, select **Save feedback**, and close the app.
4. Run `run_demo` once more. Log in as `gracie` and select the same row in **My plans → Meetup feedback** to see or edit the saved answers. Log out and sign in as `henry` to see his own **Finish meetup** action for `gracie`.

Run `mvn -Dtest=MeetupRankingTest test` to replay two introduction rounds across a SQLite restart. The test compares the next deck after your own survey with one where only the other student answered.

### Rating walkthrough

Old ratings keep their score and note. An unchecked legacy checkbox leaves the new willingness question unanswered.

| Before finishing a meetup | After saving feedback |
| --- | --- |
| ![Finish meetup action for Henry at the Robarts study meetup](docs/images/buddy-rating-before.png) | ![Saved five-star meetup survey with a matching preference](docs/images/buddy-rating-saved.png) |

```mermaid
sequenceDiagram
    actor Student
    participant V as BuddyRatingView
    participant C as RateBuddyController
    participant I as RateBuddyInteractor
    participant D as Rating data access
    participant P as RateBuddyPresenter
    Student->>V: Finish meetup with the selected buddy
    V-->>Student: Open the survey for this buddy and event
    Student->>V: Answer the three questions
    V->>C: Save feedback
    C->>I: Submit rating input
    I->>I: Create and validate BuddyRating
    I->>D: Save if both joined and the event has started
    D-->>I: Saved or ineligible
    I->>P: Present outcome
    P-->>V: Update the view model
    V-->>Student: Show confirmation or explain the error
```

## Track D profile enrichment

Set `CAMPUSBUDDY_LLM_API_KEY` to generate a preference summary with Gemini. Requests contain the selected built-in weekend preset and recognized community IDs. Names, bios, custom weekend text, contact details, UTORids and previous summaries stay in the application.

Without a key or when the service fails, the app builds the summary locally from the same categories. If no category is selected, the saved summary is preserved. SQLite stores it with the profile across launches.

## Try the profile editor

To see a populated profile immediately, run `app.Main` with `--dev-user=henry` and select **Profile**. The left side shows the signed-in student’s editable profile and private settings. The match card on the right shows the saved public details.

For a persistence demo, run with `--sqlite`, sign up or log in, and open **Profile**. Type a custom weekend style, select communities, and set contact sharing under **Private Settings**. Click **Save Profile**. Quit and relaunch from the same directory, then log back in to see the saved profile. A recorded UTORid stays pending until verification.

## Community introductions and messages

The [shared recommendation design](docs/shared-recommendation-core.md) describes the behavior signals and score budget available to the event, buddy and community screens.

As a student, I want to find people who share my goals and message the ones who also want to meet me.

| Use case | In the app |
| --- | --- |
| Complete registration | Choose current goals, interests, preferred group formats and card visibility. The options are private, public, or public with matching enabled. Registration resumes here after an interrupted first visit. |
| Edit a card | Open **Profile → Edit matching profile**. Add an optional bio and up to five JPEG/PNG photos. Click a thumbnail to remove it. Public profiles open within the main window from introductions, messages, course buddies and activity rosters. Use the back button to return to the same person, conversation or activity. |
| Add private availability | Enter weekly Toronto-time free blocks and an optional preferred meeting place. To preview free time from a UofT timetable, select a PDF, PNG or JPEG, confirm sending it to Gemini, then edit the proposed times before saving. Manual entry works offline. |
| Meet people | On the first eligible sign-in, view up to three previously unseen profiles with photos. Open **View introductions** on Today or **Profile → Introductions** to resume the deck. Use the left/right arrow keys or click **Pass** or **Like**. After the last choice you return to the page where you opened the deck. Fewer available people produce fewer cards. |
| Find activities | Select **Recommended for you** in Community. The feed ranks upcoming events with space that you have yet to join. Declared interests, Toronto free time, survey focus and recent activity determine the order. [Activity scoring and demo](docs/activity-recommendations.md) |
| Send a message | After a mutual like, open **Messages** in the top navigation. Select a match, type a message and press Enter or **Send**. An open conversation refreshes as the other student replies. Pausing matching pauses new messages, and both participants retain their history. |

### Desktop walkthrough

For a temporary demo, run `app.Main --dev-user=henry`, like Gracie, then sign in as Gracie in the same running app and like Henry. Open Messages to start their conversation. The seeded login details are in `InMemoryCampusBuddyStore`. For persistence, launch normally or with `--sqlite`. Two instances launched from the same directory share the campus database. On a current introduction, **Suggest an opener** offers a question to copy into Messages after a mutual like. [Conversation starter walkthrough](docs/buddy-introductions.md#demonstrate-the-conversation-starter)

| Registration | Introduction | Conversation |
| --- | --- | --- |
| ![Required choices and optional details](docs/images/social-registration.png) | ![Introduction with pass and like controls](docs/images/social-introduction.png) | ![A mutual match exchanging messages](docs/images/social-inbox.png) |

### Ranking and persistence

SQLite reserves at most three unseen profiles per eligible 210-minute round, including across simultaneous sessions. The shared recommendation use case orders eligible people by declared profile overlap, personal activity and meetup feedback. Equal scores use the account ID. Either person’s explicit refusal excludes the pair. Likes and passes record decisions about that person. Mutual likes open messaging.

```mermaid
sequenceDiagram
    participant Student
    participant App as CampusBuddy
    participant DB as Campus database
    Student->>App: Sign in and complete profile
    App->>DB: Save answers and claim introductions
    DB-->>App: Up to three eligible photo cards
    Student->>App: Like or pass
    App->>DB: Record the decision and check for a mutual like
    DB-->>App: Mutual likes open a conversation
    Student->>App: Send a message
    App->>DB: Append to the shared thread
```

Timetable import uses the existing Gemini configuration. The application sends the selected timetable after confirmation and saves only the free times the owner accepts. [Gemini document input](https://ai.google.dev/gemini-api/docs/document-processing)

The demo uses three CC0 photographs. *Camera* is by Lav Varshney, *Chelsea* by Stefan van der Walt and *Coffee* by Rachel Michetti. [Image credits](https://scikit-image.org/docs/stable/api/skimage.data.html)
