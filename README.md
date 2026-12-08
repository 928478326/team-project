# CampusBuddy

CampusBuddy is a Java Swing app for University of Toronto students to find people to study with or join for campus activities.

[Run the three-minute presentation demo](demo/three-minute/README.md) with a fresh copy of the prepared SQLite campus.

## Team and MVP ownership

| Track | Member (GitHub) | Lead use cases |
| --- | --- | --- |
| A | Gracie (@graceliu369) | Sign up, log in, log out; post-meetup feedback |
| B | Lufeng Cheng (@Evier-C) | Browse, publish and join community events; personal calendar |
| C | @928478326 | Edit course schedule, match course buddies; notification center, reminders and schedule conflict checks |
| D | @z-henry1145 | Edit profile, profile enrichment and matching-profile experience |

The sections below describe the implemented user-facing behavior and shared extensions. See the [pull request history](https://github.com/928478326/team-project/pulls?q=is%3Apr+is%3Amerged) for individual contributions and reviews.

## Desktop navigation

| Destination | What you can do |
| --- | --- |
| Today | See today's bookings, same-day activity suggestions and free time in Toronto. |
| Activities | Browse the two-column photo feed, filter by community and date, open an organizer's card, and join. Use **+ New activity** to publish a general activity or start with the study-table template. |
| Find people | Browse eligible profiles in personalized match order, including people you have liked. Open a profile or choose **Course buddies** to find classmates by course, lecture or tutorial. |
| My plans | Scroll up and down through calendar months, manage weekly course times, export an ICS file, or open a past meetup to give feedback. |
| Messages | Select a conversation to see its messages, reply, or open the other student's profile. Drafts follow each conversation while signed in. |
| Profile | Edit the public card, matching preferences, contact sharing and private account details. Under **Introductions**, resume the remaining cards from this sign-in. Use **Logout** to switch accounts. |
| Course Times | Enter actual weekly class times for pre-join conflict checks. |
| Notification bell | View reminders, unread counts and read states. |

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
| Browse events | **Today → For you** shows your first pick. **See all picks** opens **Activities → For you**, with up to three picks followed by the rest of the catalog. Select **All activities** to browse by date. | Choose **Any date** to include past and cancelled events. Booked and full activities remain visible with their attendance status. |
| Publish an event | Open **+ New activity** and fill in the form: community, title, optional description, maximum number of people including you (2–100), and a start and end time in Toronto time. | The event appears in the list for everyone, and you join it as its first participant, so it is on your calendar right away. Publishing does not run the schedule check that joining does, because you chose the time yourself. A missing title, an invalid limit, a start time that is not in the future, or an end that is not after the start or is more than 24 hours later keeps the form as typed and explains what to fix. |
| Join an event | Select an event and choose **Join event**. | The student takes one spot, and the organizer and everyone already going receive a notification. Joining again changes nothing. An event that is full or has already started cannot be joined, even if two students try for the last spot at the same moment. |
| Cancel an RSVP | Open the joined activity in **Activities**, or select it in **My plans** and choose **Manage activity**. Click **Cancel RSVP** before it starts. | Your spot becomes available, the activity leaves your calendar, and the organizer and everyone still going receive a notification. Organizers cannot cancel their RSVP; they cancel the event instead. |
| Edit an event | As the organizer, open your activity before it starts and choose **Edit details**. Change the title, description, limit, start or end time and save. | Everyone who joined receives a notification and can cancel their RSVP if the new time does not suit them; editing does not run the schedule check. A limit below the number already going, a start time that is not in the future, or an end that is not after the start or is more than 24 hours later reopens the dialog with the reason. Saving without changes changes nothing. |
| Cancel an event | As the organizer, open your activity before it starts, choose **Cancel event** and confirm. | The activity shows as cancelled, can no longer be joined or changed, and leaves calendars, reminders, conflict checks and ratings. Everyone who joined receives one notification. |
| See who's going | Open an activity you joined or organize in **Activities** and click the people icon next to its actions. Selecting an activity in **My plans → Calendar** opens the same list. | The organizer is listed once at the top, followed by the other guests, each linking to their public profile. **Back to activity** returns to the details. Students who have not joined do not see the icon. |
| View my calendar | Open **My plans → Calendar** and move between months. | Every joined event appears on its day in Toronto time, together with Ontario public holidays. |
| Export my calendar | In **My plans → Calendar**, choose **Export .ics** and pick a file. | The month's joined events are saved as a calendar file that Google Calendar and Apple Calendar can import. |

Activities published before organizers joined their own activities automatically keep their organizer off the guest list. The organizer does not take a spot, the activity is not on their calendar, and they cannot rate the others. They can still edit, cancel and see who is going, and once they join with **Join event**, the activity works like a new one: they are its first participant and cannot cancel their RSVP.

**External API:** [Nager.Date](https://date.nager.at/) public holidays (`GET /api/v3/PublicHolidays/{year}/CA`). CampusBuddy keeps only holidays observed in Ontario. If the API cannot be reached, the calendar still opens without holidays.

To try Track B with the demo data, run `app.Main --demo` and log in as `gracie` with `pass1234`.

Students can also open **Community → Find communities**, select a suggested community and browse its events. [Community directory walkthrough and two-day demo](docs/community-recommendations.md)

## Track C MVP — course schedules and buddy matching

**Use case lead:** @928478326.

**User story:** As a UofT student, I want to record my courses and find classmates who share my courses, lectures or tutorials, so that I can find relevant study partners.

| Use case | What the student does | Result |
| --- | --- | --- |
| Edit schedule | Open **Find people → Courses & free time**, enter a course code and lecture/tutorial section, and select **Add / Update** or **Remove Selected**. | The student's own enrollment records are updated. Invalid input is rejected without discarding the previously saved schedule. |
| Match course buddies | Open **Find people → Course buddies** and choose any section, same lecture or same tutorial. | Eligible classmates are ranked by shared courses and sections. The current student is excluded, and matching preferences are respected. |

Course enrollments are saved in SQLite in normal mode. The course catalog is bundled locally; this feature does not require a live timetable API.

## Track C extensions — notifications and schedule conflicts

**Use case lead:** @928478326.

**User stories:** As a student, I want to receive reminders for upcoming activities and pending meetup feedback, and check my timetable before joining an activity, so that I can plan my time and avoid known scheduling conflicts.

| Use case | What the student does | Result |
| --- | --- | --- |
| View notifications | Open the notification bell and refresh the list if needed. | The student sees their own notifications and unread count. |
| Mark as read | Select a notification and choose **Mark as read**. | Its read state is saved for that account. |
| Remind events | Sign in or refresh notifications while an activity or feedback reminder is due. | Upcoming joined activities can produce 24-hour or 1-hour reminders; pending feedback produces a reminder that is removed after the relevant feedback is answered. Duplicate reminder keys are not inserted. |
| Edit class times | Open **Course Times**, enter weekly Toronto-time class meetings with start/end times and date ranges, and save. | The student's confirmed class times are saved separately from course enrollment and private availability. |
| Check conflicts | Select an activity and choose **Join event**. | Known class-time and joined-activity conflicts are checked before joining. A confirmed conflict or missing course times requires confirmation; otherwise joining proceeds normally. A student can cancel or explicitly override a warning. Only joining runs this check; publishing or editing your own activity does not. |

Class times and notification read states persist in SQLite and are isolated by account. Timetable saves and pre-join checks are ordered on a background worker to prevent checking stale saved data; Swing updates return to the event thread.

### Try the Track C demo

Run `app.Main --demo` for a seeded in-memory campus, or use `--sqlite` to demonstrate persistence.

1. Add a course in **Courses & free time**, then open **Course buddies** to compare section filters.
2. In **Course Times**, enter a class meeting using the format below, choosing a date range and weekday that cover an upcoming activity.
3. Try joining an activity at a conflicting time, cancel the warning, then retry and explicitly approve it. Try a non-conflicting activity to see the normal join flow.
4. Open the notification bell, refresh and mark an available reminder as read. In SQLite mode, restart and sign in again to demonstrate the saved state.

```text
CSC207H1F LEC0101 | MONDAY | 10:00 | 11:00 | 2026-09-01 | 2026-12-07
```

The dates above illustrate the input format; adjust them for the actual demo date. Notifications open the relevant feature page rather than a specific activity, and previously generated event reminders may remain after rescheduling or cancellation.

## Run the account demo

Use Java 11 and Maven. From an IDE, run `app.Main` with the program argument `--sqlite`. With Maven, run:

```sh
mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=app.Main -Dexec.args=--sqlite
```

Register a new account, log out, close the app, and run it again from the same directory. Log in with the original password. Ordinary launches and `--sqlite` open `data/campusbuddy.db` with your saved accounts and activities. Every launch opens the login screen.

For a temporary sample campus, use `--demo`. To install the presentation data into the current directory’s SQLite database, explicitly run `app.Main --seed-demo`. This adds sample students, activities, RSVPs and mutual introductions. In this mode the original `u-henry` sample account is upgraded from `pass1234` to `12345678` if it still uses the old password. The other sample accounts (`gracie`, `james`, `herry`, `alex`, `maya`, `noor` and `ravi`) use `pass1234`. Subsequent ordinary launches can use the saved data.

Run `mvn clean verify` for the tests, including the architecture dependency check. The coverage report is generated at `target/site/jacoco/index.html`.

## Post-meetup buddy ratings

**MVP lead** — Gracie (@graceliu369).

As a student, I want to record how a meetup went and whether I would meet that buddy again, so my past experience can inform future buddy matches.

| Use case | What the student sees |
| --- | --- |
| Find a buddy to rate | In **My plans**, open an activity under **Past meetups**. Choose **Meetup feedback**, select a buddy from that activity, and click **We met**. |
| Rate or update a meetup | Rate this meetup (1–5), choose what matters for your next match, and indicate whether you would meet this buddy again (Yes / Not sure / No). Select a saved response to edit it. |

### Try the ratings demo

Every introduction round uses the student's profile and recent activity. After a confirmed meetup, a verified match to their latest survey priority earns ten extra points. A positive rating of that buddy carries more weight when recent. An explicit refusal from either person closes the introduction. **Other** and **No preference** clear the previous priority. Custom text and private notes stay in Ratings. [Buddy scoring and demo](docs/buddy-introductions.md)

For example, a student who likes gaming sees another gamer first. After choosing **Overlapping free time**, a new buddy who is free at the same time can appear ahead of a gamer whose schedule does not overlap.

For a quick walkthrough, run `app.Main --demo` and log in as `gracie` with `pass1234`. In **My plans**, open **Post-Midterm Hotpot Hangout** on yesterday's date. Choose **Meetup feedback** and select Alex or Henry.

To demonstrate persistence with a fresh SQLite database, start in the project root with Java 11, Maven and the `sqlite3` command available. Run these commands in one shell and keep it open for the walkthrough.

```sh
project_dir="$PWD"
demo_dir="$(mktemp -d)"
cd "$demo_dir"
run_demo() {
    mvn -f "$project_dir/pom.xml" compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
        -Dexec.mainClass=app.Main -Dexec.args=--seed-demo
}
run_demo
```

1. Start the app once to install the sample accounts, then close it.
2. Load the shared Robarts study meetup by running `sqlite3 data/campusbuddy.db < "$project_dir/demo/rating-meetup.sql"`.
3. Run `run_demo` again. Log in as `gracie` and open **My plans**. Use the month heading to jump to January 2025, then open **Robarts study meetup → Meetup feedback**. Select Henry, choose **We met**, answer the three questions and save.
4. Close the app and run `run_demo` once more. Reopen Henry's feedback from the same activity to see or edit the saved answers. Log in as `henry` to give his own feedback about Gracie.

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

Set `CAMPUSBUDDY_LLM_API_KEY` to generate a preference summary with Gemini. For a profile summary, the app sends only the selected built-in weekend preset and recognized community IDs.

Without a key or when the service fails, the app builds the summary locally from the same categories. If no category is selected, the saved summary is preserved. SQLite stores it with the profile across launches.

## Try the profile editor

To see a populated profile immediately, run `app.Main --demo`, log in as `henry` with `12345678`, and select **Profile**. The left side shows the signed-in student’s editable profile and private settings. The match card on the right shows the saved public details.

For a persistence demo, run with `--sqlite`, sign up or log in, and open **Profile**. Type a custom weekend style, select communities, and set contact sharing under **Private Settings**. Click **Save Profile**. Quit and relaunch from the same directory, then log back in to see the saved profile. A recorded UTORid stays pending until verification.

## Community introductions and messages

The [shared recommendation design](docs/shared-recommendation-core.md) describes the behavior signals and score budget available to the event, buddy and community screens.

As a student, I want to find people who share my goals and message the ones who also want to meet me.

Choosing **Public card + buddy matching** allows the app to send your public bio and matching goals to Google Gemini when another student uses **Match with Gemini** to find people. The request labels candidates by number. Details you write in your bio can still identify you. To opt out of future people matching, open **Profile → Edit matching profile** and save **Public card only** or **Private card**.

| Use case | In the app |
| --- | --- |
| Complete registration | Choose current goals, interests, preferred group formats and card visibility. The options are private, public, or public with matching enabled. Registration resumes here after an interrupted first visit. |
| Edit a card | Open **Profile → Edit matching profile**. Add an optional bio and up to five JPEG/PNG photos. Click a thumbnail to remove it. Public profiles open within the main window from introductions, messages, course buddies and activity rosters. Use the back button to return to the same person, conversation or activity. |
| Add private availability | Enter weekly Toronto-time free blocks and an optional preferred meeting place. To preview free time from a UofT timetable, select a PDF, PNG or JPEG, confirm sending it to Gemini, then edit the proposed times before saving. Manual entry works offline. |
| Meet people | Open **Find people** for the ranked profile list and shared interests. From **Today** or **Profile → Introductions**, resume up to three introductions from this sign-in and choose **Pass** or **Like**. |
| Find activities | Enter an optional goal on **Today**, **Activities**, or **Find people** and choose **Match with Gemini**. With `CAMPUSBUDDY_LLM_API_KEY` configured, activities, communities and people are refined using that goal and public descriptions from up to twelve eligible candidates. Local picks appear first and work offline. [Activity scoring and demo](docs/activity-recommendations.md) |
| Send a message | After a mutual like, open **Messages** in the top navigation. Select a match, type a message and press Enter or **Send**. An open conversation refreshes as the other student replies. Pausing matching pauses new messages, and both participants retain their history. |

### Desktop walkthrough

For a temporary demo, run `app.Main --demo`. Sign in as `henry` with `12345678` and open **Messages**. Gracie, James and Herry each have a separate conversation with Henry. Sign in as the recipient with `pass1234` to read and reply. For a persistent sample inbox, launch once with `--seed-demo` and reopen with `--sqlite`. Two instances launched from the same directory share the campus database. On a current introduction, **Suggest an opener** offers a question to copy into Messages after a mutual like. [Conversation starter walkthrough](docs/buddy-introductions.md#demonstrate-the-conversation-starter)

| Registration | Introduction | Conversation |
| --- | --- | --- |
| ![Required choices and optional details](docs/images/social-registration.png) | ![Introduction with pass and like controls](docs/images/social-introduction.png) | ![A mutual match exchanging messages](docs/images/social-inbox.png) |

### Ranking and persistence

Each sign-in reserves up to three distinct eligible profiles. A newer sign-in replaces the previous round for the same account. The shared recommendation use case orders eligible people by declared profile overlap, personal activity and meetup feedback. Equal scores use the account ID. Either person’s explicit refusal excludes the pair. Likes and passes record decisions about that person. Mutual likes open messaging.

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

## Domain entities and architecture

Representative entities from [the entity layer](src/main/java/entity):

| Entity | Core fields | Domain behavior |
| --- | --- | --- |
| `User` | User ID, username, password hash, public/private profiles and internal persona | Normalize identity and return updated immutable profile copies. |
| `Event` | Event ID, community ID, creator ID, title, capacity, start and end time, cancellation state | Validate capacity, title and end time; determine whether an event is open, has started, has ended or has space; edit or cancel by returning a new value. |
| `CourseEnrollment` | User ID, course code, lecture and tutorial sections | Normalize and validate course and section identifiers. |
| `WeeklyClassTime` | Label, weekday, start/end times, first/last dates | Check overlap with an activity window in the given time zone. |
| `Notification` | Notification ID, owner ID, type, message, target ID, creation time, read state | Validate required fields and return a read copy. |

```mermaid
flowchart TD
    View["Swing Views"] --> Controller["Controllers"]
    Controller --> Input["Use Case Input Boundaries"]
    Interactor["Interactors"] -. implements .-> Input
    Interactor --> Entity["Entities"]
    Interactor --> Output["Use Case Output Boundaries"]
    Interactor --> Port["Use Case Data Access Interfaces"]
    Presenter["Presenters"] -. implements .-> Output
    Presenter --> VM["ViewModels and State"]
    View --> VM
    DAO["SQLite / In-memory / HTTP Adapters"] -. implements .-> Port
    Builder["AppBuilder / Feature Composition"] --> View
    Builder --> Interactor
    Builder --> DAO
    Builder --> Presenter
```

The diagram shows representative source dependencies, not the order of runtime calls. The composition root assembles concrete implementations; the use cases depend on their own interfaces rather than Swing or storage implementations.

- **Dependency Inversion:** interactors accept use-case data access and output boundaries, allowing in-memory and SQLite implementations and test doubles.
- **Single Responsibility:** the conflict interactor checks business rules, while the presenter and Swing prompt handle UI state and confirmation.
- **Strategy:** `CourseMatchStrategy` separates scoring from eligibility and filtering; `DefaultCourseMatchStrategy` supplies the default scoring policy.
- **Builder and Observer:** `AppBuilder` assembles features, and ViewModels publish state changes to subscribed views.

## External APIs and persistence

| Integration | Purpose | Failure behavior |
| --- | --- | --- |
| [Nager.Date](https://date.nager.at/) | Retrieve Canadian public holidays for the Ontario calendar. | Calendar remains available without holiday data. |
| [Gemini API](https://ai.google.dev/gemini-api/docs) | Optional profile summaries, conversation suggestions and timetable import. | Profile summaries have a local fallback; manual availability editing remains available without an API key. |

The repository contains concrete gateway implementations and gateway tests. Live service access depends on connectivity and, for Gemini, a configured API key; verify live calls before the presentation.

Normal mode uses `data/campusbuddy.db` for account/profile data, events and participation, course enrollments and class times, ratings, social data and notifications. Demo mode uses in-memory data and does not persist across launches. ICS export saves an independent calendar file.

## Testing and code quality

```sh
mvn clean verify
mvn checkstyle:check
```

The Maven verification includes JUnit tests, the [Clean Architecture dependency tests](src/test/java/architecture/CleanArchitectureDependencyTest.java), and JaCoCo's zero-missed-lines requirement for entity and use-case packages. Checkstyle is separately invoked in the [CI workflow](.github/workflows/ci.yml), which also runs the tests under Java 11 with a virtual display and audits the course rules under multiple Checkstyle versions. Coverage reports are available at `target/site/jacoco/index.html`.

The final schedule-conflict changes were independently reviewed in [PR #25](https://github.com/928478326/team-project/pull/25) and integrated into main in [PR #29](https://github.com/928478326/team-project/pull/29). They are examples of review-driven regression testing and integration.
