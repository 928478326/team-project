# CampusBuddy three-minute demo

From the repository root on macOS or Linux, run the following with JDK 11, Maven and SQLite 3.38+ on your PATH.

```sh
./demo/three-minute/start.sh
```

**Match with Gemini** needs a Gemini API key. Export `CAMPUSBUDDY_LLM_API_KEY` before launching, or put the line `CAMPUSBUDDY_LLM_API_KEY=<your key>` in a `.env` file at the repository root. Git ignores that file. Without a key the launcher prints a warning and the lists keep their local ranking.

Start the timer when Gracie’s profile appears. Each launch copies the prepared SQLite campus into a new temporary directory and dates the activities for that rehearsal in Toronto time. The launcher signs in through the normal Swing login and fills the course form. The presenter submits the change live.

| Time | Click through | What to show |
| --- | --- | --- |
| 0:00–0:22 · D | Profile → Edit matching profile → Find people | Gracie is a CSC207 TA who likes quiet board games. Point out Indoor Chill, gaming and Small group. Ravi, Henry and Maya appear in her recommendations. |
| 0:22–0:48 · C | Courses & free time → Add / Update → Course buddies → Find matches | Switch Gracie’s CSC236H1F tutorial from TUT0201 to TUT0101. Choose Any section for three classmates, Same lecture for Ravi and Henry, then Same tutorial for Ravi. |
| 0:48–1:07 · D | Messages → Ravi → Send | Ravi and Gracie have mutually liked each other. He has confirmed four seats and offered to teach. Reply “Save me a seat!” |
| 1:07–1:40 · C/B | My plans → Course times → Activities → Sports → Badminton Warm-Up → Join event → No | Point out the Friday 16:00–17:00 tutorial. For you shows Ravi’s Saturday Catan table. Switch to Sports to find a badminton partner. Trying to join the 16:30 game shows the class conflict. |
| 1:40–2:02 · B | Back to activities → Badminton Singles → Join event → people icon | Maya has booked a court for 19:00 and needs a partner. Joining takes attendance from 1 of 2 to 2 of 2. The roster shows Maya as organizer and Gracie as her singles partner. |
| 2:02–2:18 · C | Notifications → select the Tennis with Henry feedback reminder → Open related page | Show the CSC236 Study Check-In reminder and the pending tennis feedback together. |
| 2:18–3:00 · A | We met → 1 → Overlapping free time → No → Save feedback → Find people | Henry spent the tennis session asking about the final and ChatGPT. Pause before the rating. Saving No removes him from Gracie’s introductions. Ravi and Maya are still ranked. |

## Starting data

The snapshot contains four synthetic project sample accounts, their public sample images, four CSC236 enrollments, a confirmed class time, a mutual match and two chat messages. Both Friday badminton games start with one host and one open spot. Saturday’s Quiet Catan Night has Ravi and Maya at the table. The tennis meetup ended yesterday and has no rating. The study check-in is three hours ahead so the application generates its own reminder at login.

To show the host’s side after Gracie joins, sign in as `maya` with `pass1234` in the same session. Open **Activities → Sports → Badminton Singles** to see **You’re hosting**, both players and the host controls. **Notifications** contains the new RSVP.

To check the reverse direction after the demo, use **Profile → Logout**, sign in as `henry` with `12345678`, then open **Find people**. Gracie is absent from Henry’s list too.

For manual setup, use `gracie` with `pass1234`. Under **Find people → Courses & free time**, enter `CSC236H1F`, `LEC0101` and `TUT0101`, then open **Profile**. Press **Add / Update** when you reach the course segment.
