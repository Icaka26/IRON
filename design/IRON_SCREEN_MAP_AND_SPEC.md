# IRON — Complete App Tree, Screen Map & Visual Specification

## 1. Visual Design System
- **Primary Brand Accent:** Deep Blue (`#1E3A8A`), Dark Deep Blue (`#172E6E`), Bright Accent (`#3B82F6`), Soft Blue Tint (`#EBF1FF`)
- **Surfaces & Typography:** Crisp Editorial White (`#FFFFFF`) & Off-White (`#F5F5F7`) with Iron Dark (`#121214`) text (full Dark Mode on `#0C0D10` / `#14161B`)
- **PR Trophy Milestones & Badges:** Animated Monochrome Obsidian/Silver emblems (`#121214` / `#CBD5E1` / `#FFFFFF`) with metallic shimmer sweeps; Metallic Gold (`#D4AF37`), Silver (`#94A3B8`), Bronze (`#B87333`) strictly for Trophies, PR Stars, and Podiums
- **Muscle Intensity Heatmap (Green -> Red):** `#22C55E` (Fresh) -> `#84CC16` -> `#EAB308` -> `#F97316` -> `#EF4444` (Peak Load)
- **Natural Meal Colors:** Leaf Green (`#15803D`), Lean Terracotta (`#B45309`), Grain Gold (`#A16207`), Berry Rose (`#BE185D`), Ocean Teal (`#0F766E`)
- **Fire Streak Indicator:** Warm Flame Orange (`#F97316`) + 16h Ice Freeze Blue (`#38BDF8`)

---

## 2. Complete App Screen Tree — Master Architecture (v2.0)

```text
IRON APP ENTRY (AUTH & ONBOARDING ROOT)
├── 01–03C AUTH & VERIFICATION (AuthAndOnboardingScreens.kt)
│   ├── 01  Welcome Splash (Anvil Emblem, Register / Sign In)
│   ├── 02  Register Account (Email | Phone top switch, Name, 2x Password, Phone)
│   ├── 03  Sign In (Email | Phone top switch, Password, Forgot Password 3-step Reset)
│   ├── 03B 6-Digit Verification Modal (Resend Email OTP / Android Phone Notification OTP / Admin 000000)
│   └── 03C Optional Google Cloud Sync (Secondary action — never forces Google popup)
│
├── 04–07  ONBOARDING (AuthAndOnboardingScreens.kt)
│   ├── 04  DOB & Gender
│   ├── 05  Weight, Height (EU Metric kg/cm | US Imperial lbs/ft) & Live BMI Meter
│   ├── 06  Allergies & Dietary Exclusions Guard
│   └── 07  Goal Phase (Bulk, Lean Bulk, Maintenance, Cut, Aggressive Cut -> Auto TDEE/Macros)
│
├── MAIN 5-TAB NAVIGATION SHELL (MainActivity.kt)
│   ├── BRANCH 1 / TAB 1: HOME — Central App Shell (08–08D) (DashboardScreen.kt)
│   │   ├── 08  Deep-Navy Header Bar: @Handle/Avatar • Dark Mode • Quick Timer • Fire Streak Pill • Settings & Hub
│   │   ├── Quick Branch Strip: 52-W Heatmap • PR Milestones • AI PR Day • Profile & Badges • Wearables
│   │   ├── 08B Streak Shield & 52-Week GitHub Heatmap Modal (Rest Days, 16h Freeze, Holiday Timeout)
│   │   ├── 08C Daily Macros Ring + Hydration & Drinks (auto-adds eaten meal water) + Daily Supplements
│   │   ├── PR Trophy Milestones & Rank Card ──► Opens 13C PR Trophy Milestones OR Branch 4 Arena
│   │   └── 08D Today's Split Exercise List (opens 12C) & Body Metrics / Live BMI / Weight Trend
│   │
│   ├── BRANCH 2 / TAB 2: TRAIN — Training Hub (09–13C) (TrainingAndTimerScreens.kt & PrTrophyMilestonesScreen.kt)
│   │   ├── Top Workout Day Fire Streak Momentum Strip (opens 08B Streak & Heatmap)
│   │   ├── 09  3 Sub-Modes: My Workout (default first) | Custom Builder | AI Split Generator
│   │   ├── 10  Active Workout Log + Anatomical Muscle Map + Reorderable Exercise List
│   │   ├── 10A Exercise Library & Mid-Session Swap (31 exercises, Muscle & Equipment filters)
│   │   ├── 11  Live Lock Screen Active Timer Overlay
│   │   ├── 12  Precision Rotary Rest Timer (+15s/+30s, Pause/Skip)
│   │   ├── 12B Active Set & Weight Log (W/N/D/F tags, Barbell Plate Calculator, Gold Star PRs, Form/Notes)
│   │   ├── 12C Exercise Progress & Ranks (strength chart, lift leaderboard podium, recent PRs)
│   │   ├── 13  PR Celebration Popup (Metallic Gold Trophy + Share to Arena + Open 13C)
│   │   ├── 13B Post-Workout Summary (Duration, Volume, PRs, Green-to-Red Muscle Intensity Heatmap)
│   │   └── 13C PR Trophy Milestones (Monochrome Hall, Personal Records Vault, 31 Animated Badges, Tracker)
│   │
│   ├── BRANCH 3 / TAB 3: FUEL — Nutrition & Private Body Vault (14–15C) (NutritionAndProgressScreens.kt)
│   │   ├── 14  Daily Meal Plan (Natural food color cards, AI Meal Plan, Custom Meal Builder, Hydration sync)
│   │   ├── 15  Meal Detail & 1-Tap AI Macro-Matched Swap (Allergy Guard enforced)
│   │   ├── 15B Private Body Vault Lock (Device Face Scan / Biometrics + PIN — stored privately on device)
│   │   └── 15C Private Transformation & AI Scan (Day 1 vs Latest comparison, numbered 1-2-3-4 insights, Share Collage)
│   │
│   ├── BRANCH 4 / TAB 4: ARENA — Community & Leaderboards (16–18) (ArenaSocialScreens.kt)
│   │   ├── 16  Community Feed (Lift photos/videos, PR cards, Likes/Comments/Shares, Clone Split)
│   │   ├── 17  Community Channels & Direct Messages (DMs)
│   │   └── 18  Most Improved Leaderboard (Gold/Silver/Bronze Podium + Athlete Profile inspection)
│   │
│   └── BRANCH 5 / TAB 5: CALENDAR — History & AI PR Day (21, 21B) (CalendarHistoryScreens.kt)
│       ├── 21  Workout Calendar (Month Grid, Now jump, Start-to-Today Timeline, Saved Session Detail)
│       ├── 21B AI PR Day Auto-Plan (Auto-scheduled PR date, Warm-up ramp, 3 Heavy 1RM Attempts, Start PR Session)
│       └── Saved Week Archive (Past week plans start-to-end with volume & PR breakdown)
│
└── INDEPENDENT SETTINGS & UTILITY HUB (Overlay reachable from Home & Calendar — HealthAndSettingsScreens.kt)
    ├── 22  Athlete Profile (Banner, Avatar, @Handle, Bio, Weight/BMI, 6 Trophies vs 25 Badges, Pinned Split, 13C Launcher)
    ├── 20  Security & Resend Studio (Dark Mode, EU/US Units, 2FA, Auto-Lock Vault, Security Audit Log, Resend App News Broadcast, Help & Support)
    └── 19  Wearables & Health Sync (Android Step Sensor, Sleep Recovery, Fatigue Alerts)
```

---

## 3. Screen-by-Screen Reference (01 – 22)

| Screen | Name | What It Looks Like & How It Works |
| --- | --- | --- |
| **01 – 03C** | Welcome, Register & Sign In | Editorial white canvas with IRON anvil logo; top **Email \| Phone** segmented switch, 6-digit Resend email / phone notification verification (or preview admin code `000000`), 3-step password reset, and optional Google Cloud Sync (`03C`). |
| **04 – 07** | Onboarding & Metrics | 4-step guided intake with EU Metric (`kg/cm`) & US Imperial (`lbs/ft`) toggle, live BMI gauge, Allergy Guard pills, and Goal Phase selector auto-calculating daily calories & macros. |
| **08 – 08D** | Home Dashboard (Central App Shell) | Deep-Navy header bar (`@Handle`, Dark Mode, Quick Timer, Fire Streak Pill `08B`, `Settings & Hub`), quick branch shortcut strip, Daily Macros & Hydration (`08C`), PR Trophy Milestones card, and Today's Split + Body/BMI (`08D`). |
| **09 – 10A** | Training Hub & Exercise Swap Library | Top Workout Day Fire Streak banner, `My Workout \| Custom \| AI Plan` order, Anatomical Muscle Map, reorderable lifts with save/reset prompt, and searchable 31-exercise swap catalog. |
| **11 – 12C** | Live Lock Screen, Rotary Timer, Set Log & Progress | Pre-workout tap opens **12C** (strength chart & lift rank); active workout opens **12B** (`W/N/D/F` tags, Barbell Plate Calculator, live Gold Star PRs, Form/Notes) and triggers **11–12** Rotary Rest Timer + Live Lock Screen bar. |
| **13 / 13B** | PR Celebration & Post-Workout Summary | Instant Gold PR Trophy popup on broken records; finishing a session displays **13B** with banner, duration, total tonnage, PRs broken, and **Green-to-Red Muscle Intensity Heatmap**. |
| **13C** | PR Trophy Milestones | Full-screen editorial monochrome hall: searchable/sortable Personal Records vault with Est. 1RM & lift gain deltas, 31 animated monochrome shimmer badges & trophies, 3-badge profile pinning, and a live Achievement Tracker. |
| **14 – 15C** | Fuel, Natural Meals & Private Body Vault | Natural food color meal cards, automatic meal water hydration sync, 1-tap AI Macro-Matched Swap, plus a Face-Scan / PIN locked **Private Body Vault** with Day 1 vs Latest comparison, numbered `1–4` AI physique insights, and explicit share-to-Arena collage export. |
| **16 – 18** | IRON Arena, Chats & Leaderboard | Lift photo/video feed with 1-tap Clone Split, Community & DM chat channels, and Most Improved Lift Leaderboard podium. |
| **21 – 21B** | Tab 5: Workout Calendar & AI PR Day Auto-Plan | Dedicated bottom tab featuring Month Grid + `Now` jump + Start-to-Today Timeline (`21`), Saved Week Archive, and **AI PR Day Auto-Plan (`21B`)** with warm-up ramp & 3 heavy 1RM attempts loadable via **Start PR Session**. |
| **19 / 20 / 22** | Independent Settings & Utility Hub | Dedicated full-screen overlay (`<- Back`) unifying **Athlete Profile (`22`)** (banner, bio, 6 Trophies vs 25 Badges, Pinned Split), **Security & Resend Studio (`20`)** (2FA, Auto-Lock Vault, Audit Log, Resend App News Broadcast, Support), and **Wearables & Health Sync (`19`)**. |
