# Worthour

**Is your subscription really worth it?**

Worthour is an Android app that tracks your subscriptions and tells you whether each one is worth what you pay. It measures how long you actually use each service on your phone and turns that into a **cost per hour**.

> Mobile Programming · Team 3
> 오경훈 (22102004) · 이찬행 (22102010)

---

## Why

- **They pile up.** Video, music, cloud, apps. Each fee is small, so the total is easy to miss.
- **They renew silently.** Auto-renewal and free trials become paid plans without anyone noticing.
- **Their value is invisible.** We know what we pay. We don't know how much we actually use.

Typical trackers show a list of subscriptions, payment reminders and a monthly total.
Worthour adds **real usage time**, a **cost-per-hour score** and a **review alert before you pay**.

## Core idea: cost per hour

```
cost per hour = (monthly fee × measured days ÷ 30) ÷ hours used in the last 30 days
```

The fee is prorated by the number of measured days (up to 30), so a score is fair even before a full 30 days are measured.

Usage time comes from Android's app usage data (`UsageStatsManager`).
A score is shown once at least 7 days of usage have been measured; before that, the badge shows Measuring.
Yearly plans are counted as yearly fee ÷ 12. (Decided in [#18](https://github.com/ohkyounghun/Worthour/issues/18).)

| Score | Cost per hour |
|-------|---------------|
| Good  | under ₩1,000/h |
| OK    | ₩1,000 – ₩2,000/h |
| Low   | above ₩2,000/h |

Example: a ₩17,000 monthly plan used for 2 hours over 30 measured days → **₩8,500 per hour**.

## How it works

1. **Register:** pick a preset or add a subscription manually.
2. **Link:** connect it to one or more apps on the phone.
3. **Measure:** read daily usage time from Android once a day.
4. **Analyze:** show the value score and alert before payment.

## Features

| Feature | Description |
|---------|-------------|
| Add subscription | Presets or manual add, linked to one or more apps |
| Usage tracking | Daily app usage time per service |
| Value analysis | Cost per hour over the last 30 days, with a Good / OK / Low score |
| Payment alerts | Before each payment. A free trial's end date counts as the first payment |
| Review before renewal | Low-score services get a "review before you pay" note in the payment alert |
| Android home screen widget | Shows the monthly equivalent total and the next payment without opening Worthour (#15) |

The payment calendar remains outside the project scope. The Home screen lists upcoming payments.

## Screens

| # | Screen | Contents |
|---|--------|----------|
| 01 | Home | Monthly total, value badge (Measuring / Good / OK / Low), upcoming payments with D-day |
| 02 | Add Subscription | Presets, billing info, analysis method (Time Tracking / Non-Time Tracking), linked apps |
| 03 | Usage Permission | Why usage access is needed, one-tap jump to Android settings, privacy note |
| 04 | Subscription Detail | Cost per hour, daily usage list, edit or delete |
| 05 | Insights | One cost-per-hour bar chart, sorted so the least-worth services come first |
| 06 | Alerts | Payment alert (free trials included) with a review note for low-score services |

## Tech stack

| Component | Used for | Category |
|-----------|----------|----------|
| UsageStatsManager | App usage time per service | Device feature |
| WorkManager | Daily usage sync, payment reminders | Android component |
| Notification | Payment alerts with review note | Android component |
| Jetpack Glance | Android launcher home screen widget | Jetpack library |
| ZXing Core &amp; zxing-android-embedded | QR code generation and camera scanning (#28) | Library |
| Room | Local database for subscriptions and usage | Jetpack library |
| Firebase Authentication | User login | External service |
| Cloud Firestore | External database for user data | External service |

> **External database: Firebase.** Based on feedback, we connect Firebase for login and remote data storage. See [#8](https://github.com/ohkyounghun/Worthour/issues/8).

## Schedule

| Week | Work |
|------|------|
| W8 – W9 | UI design & DB schema |
| W9 – W10 | Subscription CRUD & presets |
| W9 – W11 | Usage tracking & daily sync |
| W11 – W12 | Payment alerts |
| W12 – W13 | Value report & chart |
| W13 – W14 | Firebase login & external DB ([#8](https://github.com/ohkyounghun/Worthour/issues/8)), polish |
| W14 – W15 | Testing & demo video |

| Milestone | Date |
|-----------|------|
| Proposal | 10/20 |
| WIP | 11/9 – 11/13 |
| Final | 12/6 |
| Interview | 12/8 |

## Roles

**오경훈: usage & value analysis**
- Usage access permission screen
- Usage tracking and daily sync
- Cost-per-hour logic and value score
- Insights screen with chart
- Review note in payment alerts
- Sign-in and backup (#27)

**이찬행: subscription & payment management**
- Figma design, app theme and navigation
- Add, edit, presets and analysis method
- Home screen and Subscription Detail screen
- Payment alerts (free trials included)
- QR sharing (#28)

**Together (week 1):** data model, Room database, screen skeleton and notification helper.

> Roles were rebalanced after the scope cut. Proposal under discussion: [#19](https://github.com/ohkyounghun/Worthour/issues/19).

## First Consultation and Next Steps

- **External database and sign-in (#8).** The instructor recommended adding an external database for the final assessment and suggested sign-in as a starting point. We will decide how to connect remote storage to the app and which account data would benefit from being stored remotely. Account-based backup and restoration of subscription records is one option.
- **Distinctive features.** The instructor suggested a home screen widget or QR sharing with camera scanning. We added the widget in #15 and are developing QR sharing in #28.
- **Technical stack and interview.** The instructor said the interview will prioritize the technologies listed in `AGENTS.md`. We will update it to reflect the technologies actually used and prepare to explain how each one works in Worthour.
