# HealthTracker REST API

The backend for **HealthTracker**, an app for logging workouts, setting goals and tracking progress. Built with Kotlin and Javalin, deployed to OpenShift, and used by the separate Vue web app.

| | |
|---|---|
| **Live API** | https://health-tracker-rest-git-agile-26-amy-comynshaugh.apps.ocp-rh-ai.waltoninstitute.ie |
| **Web app** | https://health-tracker-web-0euw.netlify.app |
| **Web app repo** | https://github.com/amycomynshaugh03/health-tracker-web |

## Features

### Accounts and login
- Register, log in, log out and get the logged-in user
- Passwords hashed with BCrypt and never returned by the API
- Login returns a JWT that lasts 24 hours and is sent as `Authorization: Bearer <token>`
- Every `/api` route except register, login and logout needs a valid token
- Users can only see and change their own data. Anyone else's returns 403

### Activities
- Log, view, update and delete workouts (description, minutes, calories, start time)
- An activity is always added to the logged-in user, whatever `userId` is in the body

### Goals and progress
- Create goals that count minutes, calories or number of activities between a start and end date
- Filter goals with `?status=current` or `?status=previous`
- Progress for each goal: current total, % complete, amount left, days left, amount needed per day and a predicted finish date
- Status for each goal: `NOT_STARTED`, `ON_TRACK`, `BEHIND`, `COMPLETED` or `MISSED`
- Validation: title required and 100 characters max, target above 0, end date not before the start date

### Dashboard charts
- Daily minutes, calories and activity count for the last 7, 30 or 90 days
- A timeline for each goal with **actual**, **required** and **predicted** lines

## Own feature: Streaks & Achievements

Streaks and badges reward users for being active regularly, not just for single big sessions.

### Streaks (`GET /api/streaks`)
- A day counts as **active** if it has at least one activity. Several activities on one day still count as one day
- **Current streak:** days in a row up to today. If nothing is logged yet today, it counts up to yesterday, so a streak isn't lost until a whole day is missed
- **Best streak:** the longest run of days in a row ever
- **Active today:** whether anything has been logged today

### Badges (`GET /api/badges`)
All 7 badges are returned, with whether each is earned and the date it was earned.

| Badge | How to earn it | Rule |
|---|---|---|
| First step | Log your first activity | `ACTIVITY_COUNT` 1 |
| On a roll | Be active 3 days in a row | `STREAK_DAYS` 3 |
| Week warrior | Be active 7 days in a row | `STREAK_DAYS` 7 |
| Unstoppable | Be active 30 days in a row | `STREAK_DAYS` 30 |
| Getting going | Log 10 activities | `ACTIVITY_COUNT` 10 |
| Dedicated | Log 50 activities | `ACTIVITY_COUNT` 50 |
| Calorie burner | Burn 1000 calories in total | `TOTAL_CALORIES` 1000 |

### Design choice: badges are worked out, not stored
Streaks and badges are **calculated from the user's activities on every request**. They are never saved in the database.

- **Always correct:** if an activity is edited or deleted, streaks and badges update straight away. A stored badge could stay earned after the activity behind it was deleted
- **No extra tables or migrations:** nothing to keep in sync with the activities table
- **Earned dates are still accurate:** the calculator replays activities in date order to find the exact day each badge was reached
- **Easy to extend:** each badge has a `rule` and a `threshold`, so a new badge is one line in the `Badge` enum
- **Trade-off:** it re-reads the user's activities each time. That's fine at this scale, and it could be cached later if needed

### Changes from the original plan
- **No achievements table:** dropped because of the design choice above
- **No activity types** (e.g. running vs gym): activities don't have a type field, and adding one would have meant changing the existing activity model, API and web forms
- **No personal bests:** left out to keep the feature focused and fully tested
- **Calorie badge at 1000, not 10,000:** 10,000 calories is a lot of workouts, so 1000 is reachable and easier to demo

---
## Testing

### Unit and integration tests (JUnit 5)
**207 tests**, run with **Maven → verify**.

| Area | What's tested |
|---|---|
| Services | Streak, badge, progress and dashboard rules, with a fixed `Clock` so results don't depend on the real date |
| Controllers | Every endpoint through a real running server (Unirest), including 400/401/403/404/409 cases |
| DAOs | Create, read, update and delete against H2 |
| Utils | Password hashing and JWT tokens (expiry, tampering, wrong key) |
| Mocking | `UserControllerMockTest` uses MockK to test the controller without a database |

**Coverage (JaCoCo):** 87.2% of lines, 82.8% of branches. The build **fails if line coverage drops below 85%**. The HTML report is attached to every release and every CI run.

### API tests (Postman + Newman)
As well as testing the code from the inside, the real app is tested from the outside, the same way the web app uses it.

- [postman/health-tracker.postman_collection.json](postman/health-tracker.postman_collection.json): **31 requests, 57 checks**
- Runs as one user journey: registers a new user, logs activities and goals, checks progress, streaks, badges and the dashboard, checks a second user is blocked (403), then cleans up
- Two environments: `local` (localhost:8080) and `live` (OpenShift)
- Runs in CI on every pull request against the built jar

Run it yourself (with `App.kt` running):
```bash
npx --yes newman@6.2.3 run postman/health-tracker.postman_collection.json -e postman/local.postman_environment.json
```

---

## CI/CD

Every push and pull request to `master` runs [.github/workflows/main.yml](.github/workflows/main.yml):

| Job | What it does |
|---|---|
| **Build** | Builds the jar |
| **Automated Testing** | Runs all JUnit tests and the coverage check, adds a tests/coverage table to the run summary, uploads the coverage report |
| **API Testing (Newman)** | Starts the jar and runs the Postman collection, adds a results table to the summary, uploads the report |
| **Code Quality (detekt)** | Static analysis. Fails on any new issue |
| **Documentation** | Builds the KDoc HTML site with Dokka and uploads it |
| **Deploy to OpenShift** | Only on `master`, and only after the tests, API tests and detekt pass |

[release.yml](.github/workflows/release.yml) runs when a release is published: it builds, tests and attaches the runnable jar and the coverage report to the release.

---

## Code quality and documentation

- **detekt:** static analysis on every push. It first found 160 issues. They're now down to 56, which are recorded in `detekt-baseline.xml` (mostly demo data numbers and long test lines), so only new issues fail the build
- **KDoc:** every main class, public function and data class property is documented
- **Dokka:** turns the KDoc into an HTML site, built in CI (the **KDoc Documentation Site** artifact)
- **Refactoring:** shared calculator code moved into `CalculatorHelpers`, badges driven by rules instead of hardcoded cases, and magic numbers replaced with named constants

---

## Dependencies added beyond the labs

| Dependency | Why |
|---|---|
| `org.mindrot:jbcrypt` | Hashing passwords |
| `com.auth0:java-jwt` | Creating and checking login tokens |
| `io.mockk:mockk-jvm` | Mocking in unit tests |
| `jackson-datatype-jsr310` | Sending `LocalDate` (badge dates) as JSON |
| JaCoCo (plugin) | Test coverage and the 85% minimum |
| detekt (plugin) | Static code analysis |
| Dokka (plugin) | HTML docs from KDoc |
| Newman (CI) | Running the Postman collection |

---

## AI code review

Every pull request is reviewed automatically by **PR-Agent** (Qodo) using Google Gemini, set up in [.github/workflows/ai-review.yml](.github/workflows/ai-review.yml).

- It runs when a PR is opened or updated, and posts a review comment
- `auto_improve` and `auto_describe` are turned off, so it only reviews and doesn't rewrite PRs
- The Gemini API key is a GitHub secret (`GEMINI_API_KEY`)
- Every suggestion was read and decided on, rather than applied blindly

| # | Repo / PR | Suggestion | Decision | What I did |
|---|---|---|---|---|
| 1 | rest: Goals | Goal titles had no length limit, so a long title would fail at the database instead of returning a clear error |  Accepted | Added a 100-character check that returns 400, plus a test. Later made it one shared constant used by the table and the check |
| 2 | web: Goal progress | Comparing `predictedFinish` with the goal's `endDate` as text was unreliable, because `endDate` comes back as a full date-time |  Accepted | Compare only the `yyyy-MM-dd` part of both, and only show the prediction when there is one |
| 3 | web: Goal progress | The `num()` number formatter would crash on a `null` value |  Accepted | `num()` now returns 0 for null before formatting |
| 4 | web: Dashboard | The PR used chart components that weren't in the diff |  Accepted | The components had been saved in the wrong folder. Moved them to `src/components` and committed them |

**Limits found:** the free Gemini tier allows 20 requests a day, and each push or re-run uses several of them. When the limit is reached or Gemini is busy (429/503), the review fails, so it's not a required check for merging.

## How it was built

- **Issues** for every feature and fix, each with a one-line summary and a checklist
- **A branch for each feature** (`goals`, `streaks`, `dashboard`, `tidy-up`, `api-tests` and more), merged by **pull request** after CI passes
- **Small commits** with one-line messages that link the issue 
- **A release for each finished feature**, with the jar and coverage report attached

---

## Author

Amy Comyns Haugh (20103780@setu.ie)  Agile Software Development, SETU
