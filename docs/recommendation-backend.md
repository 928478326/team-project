# From a meetup survey to the next introduction

A student asks for more classmates after a meetup. When the next introduction round opens, another student who actually shares a recorded course can move ahead of an otherwise equally suitable candidate. A different student's survey does not change this student's matching priority.

## Discovery in the desktop app

1. **Save the survey.** Ratings keeps one editable response per author, buddy and event. The ranker reads structured signals from confirmed meetups. Changing a response to “did not meet” removes that observation. Free-text notes and custom Other answers stay outside the ranking and model inputs.
2. **Check eligibility.** The existing introduction round reserves up to three unseen cards per 210-minute window. Check matching consent, candidate photo eligibility and the latest feedback in both directions. An explicit “No” about meeting again excludes that pairing. “Not sure” and an old unchecked box carry no refusal. Recheck eligibility when opening a reserved introduction and recording the like or pass.
3. **Rank eligible cards.** Start with the existing category preference score learned from likes and passes, plus shared availability and a compatible meeting place. Use the viewer's latest explicit survey priority for an additional bounded bonus on real evidence. Similar interests uses shared interest selections, activity style uses shared participation formats, availability uses overlapping weekly intervals, and the academic preference uses a shared course code. The app does not collect majors. Other and No preference clear the priority bonus. A positive personal meetup can favor the same eligible buddy. Break equal scores by candidate ID.
4. **Reserve and explain.** Save the round and its cards in one transaction. Keep coarse evidence with each offer. Show the student an explanation drawn from the offered reasons that still apply. Future eligible rounds read the latest saved feedback; editing a survey does not reshuffle cards already shown.
5. **Offer a conversation starter.** Selecting the opener button can ask Gemini to choose one of the approved topic IDs for that card. The client validates the returned choice and renders application-owned text. If the key is missing, the request times out or the response is invalid, the app uses the first supported local topic. Names, course codes, precise schedules, raw survey text, stars and chat history stay out of that request. The selected opener is a suggestion for the student to use.

**Scoring example.** Suppose Alex and Zoe each have 600 base points. Only Zoe shares the student's CSC207 course. With no survey priority they tie and Alex sorts first. Choosing “Same major or courses” gives Zoe 200 extra points for the verified overlap. The default policy also adds 200 for a student's own latest 4–5 star rating marked Yes about that eligible buddy. An incoming positive rating carries no such bonus. These values are initial product choices. A card can show a shared fact even when it did not earn a priority bonus.

The desktop demo uses SQLite or the seeded in-memory store. For a deterministic example with two identical SQLite campuses, run `mvn -Dtest=FeedbackDiscoveryFlowTest test`. The test changes one survey answer, reopens the database and checks the next deck. It also checks what happens when a buddy declines another meetup after a card has been reserved.

## Clean Architecture boundaries

| Component | Responsibility |
| --- | --- |
| `DiscoveryDialog` and `SocialController` | Render an introduction, capture the signed-in student and dispatch UI actions. |
| `DiscoveryInteractor` and `IcebreakerInteractor` | Handle round and decision requests, and limit the opener to topics supported by the current card. |
| `DiscoverySignals` and `MeetupHistory` | Compare two profiles, interpret directional feedback and score the evidence. The same policy runs with either data store. |
| `DiscoveryStore`, the SQLite adapters and `GeminiIcebreakerGateway` | Reserve the round atomically, read structured data and call the optional provider through use-case interfaces. |

The ranking policy can change without touching Swing or HTTP (single responsibility). The opener use case depends on `IcebreakerGateway`, so an in-memory selector can replace Gemini for tests (dependency inversion).

## A shared backend for a campus pilot

The next release needs a shared source of truth so two laptops can participate in the same meetup. Keep Swing as the client. Put authentication, eligibility, ranking and provider credentials in one Java service backed by PostgreSQL. Use the current domain policies and use-case ports behind thin HTTP handlers. A separately deployed Spring service can use its own JDK while the desktop client stays on Java 11. [Spring REST service guide](https://spring.io/guides/gs/rest-service/)

| Proposed operation | Responsibility |
| --- | --- |
| `PUT /me/meetups/{eventId}/feedback/{buddyId}` | Derive the author from the session. Recheck shared participation and event time. Upsert the response by author, event and buddy. A version check prevents an old draft on another device from replacing a later edit. |
| `POST /me/introduction-rounds` | Reserve the eligible deck and its evidence in a database transaction. Give a retried request with the same idempotency key its original round. Coordinate overlapping requests per student. |
| `PUT /me/rounds/{roundId}/cards/{buddyId}/decision` | Check that this card belongs to the session's active round and remains eligible. Record one like or pass and create a match once if both like each other. |
| `POST /me/rounds/{roundId}/cards/{buddyId}/opener` | Look up authorized evidence on the server. Apply a short provider timeout and render a local fallback on failure. Keep the model request outside the database transaction. |

**Latency and retries.** Benchmark round reservation on the target campus size before opening signups. The desktop implementation scans the opted-in roster. If this dominates response time, add indexed candidate retrieval by course, community and time slot, load projections in batches, and recheck eligibility when committing the final selection. Monitor round latency and duplicate reservations alongside match quality.

**Rollout order.** First migrate accounts, events, participation, surveys and rounds into a shared database and verify the full flow with two separate clients. Then pilot the ranker against the existing ranking with meetup feedback switched off. Track introductions shown, mutual matches, confirmed meetups and self-reported willingness to meet again. Compare the share of rated meetups marked “Yes” together with survey response rate and the number of confirmed meetups. Skipped surveys are missing observations. Add offline replay or a shadow ranker before changing weights for everyone.

## APIs and code references

* **Gemini.** For a local trial, supply `CAMPUSBUDDY_LLM_API_KEY` in the process environment. Set `CAMPUSBUDDY_LLM_MODEL` to override the opener model. A hosted release should make this call on the server. Structured output restricts the response shape; the application still checks whether the selected topic was offered on this card. [GenerateContent REST API](https://ai.google.dev/api/generate-content) · [Structured output](https://ai.google.dev/gemini-api/docs/structured-output)
* **Gorse.** Self-hosted recommendation engine to evaluate once the pilot has interaction history. Treat its suggestions as candidates and apply CampusBuddy's current consent and pair-specific exclusions before display. [gorse-io/gorse](https://github.com/gorse-io/gorse)
* **Amazon Personalize.** A managed alternative with a callable recommendation API after provisioning a recommender or campaign and supplying data. To compare ordering within an existing eligible pool, use the personalized ranking API with an appropriate campaign. [GetRecommendations](https://docs.aws.amazon.com/personalize/latest/dg/API_RS_GetRecommendations.html) · [GetPersonalizedRanking](https://docs.aws.amazon.com/personalize/latest/dg/API_RS_GetPersonalizedRanking.html)
* **LightFM.** A reference for an offline hybrid experiment combining profile features and interactions. Use chronological evaluation so training cannot see later feedback. [lyst/lightfm](https://github.com/lyst/lightfm)
