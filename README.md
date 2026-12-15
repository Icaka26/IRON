<div align="center">

  <img src="assets/banner.png" alt="IRON — Forge Your Body. Fuel Your Potential." width="100%" />

  <br />

  <h1>IRON</h1>
  <p><strong>FORGE YOUR BODY. FUEL YOUR POTENTIAL.</strong></p>
  <p>Strength Training • Muscle Analytics • Macro Nutrition</p>

  <p>
    <a href="#getting-started">
      <img src="https://img.shields.io/badge/Platform-iOS%20%7C%20Android%20%7C%20Web-111111?style=for-the-badge&logo=apple&logoColor=white" alt="Platform" />
    </a>
    <a href="#wearable-companion-apps">
      <img src="https://img.shields.io/badge/Wearables-Apple%20Watch%20%7C%20Wear%20OS-4B5563?style=for-the-badge&logo=smartwatch&logoColor=white" alt="Wearables" />
    </a>
    <a href="#muscle-intensity-heatmap">
      <img src="https://img.shields.io/badge/Analytics-Muscle%20Heatmaps-8E8E93?style=for-the-badge" alt="Muscle Heatmaps" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-E5E7EB?style=for-the-badge" alt="License" />
    </a>
  </p>

  <p>
    <a href="#overview">Overview</a> •
    <a href="#product-showcase">Showcase</a> •
    <a href="#core-modules">Modules</a> •
    <a href="#application-architecture">Architecture</a> •
    <a href="#getting-started">Installation</a> •
    <a href="#roadmap">Roadmap</a>
  </p>

</div>

---

## Overview

**IRON** is a high-contrast monochrome strength-training and nutrition platform inspired by modern workout trackers—combining **real-time set logging**, **progression analytics**, **green-to-red-to-black muscle fatigue heatmaps**, **allergy-aware AI meal plans**, **smartwatch companions**, and a **monthly competitive arena** in one ecosystem.

---

## Product Showcase

<div align="center">
  <img src="assets/showcase.png" alt="IRON Product Showcase — Workout Logger, Exercise Analytics, Wearable Sync, and Arena & Nutrition" width="100%" />
</div>

---

## Core Modules

### 1. Active Workout Logger
* **Granular Set Tagging:** Classify every row as `W` (**Warm-up**), numbered **Working Sets**, `D` (**Drop Set**), or `F` (**Failure**) with one-tap checkmarks and live volume totals.
* **Built-In Plate Calculator:** Automatically calculates per-side barbell plate loadouts for any target weight.
* **Rest Timer & Exercise Notes:** Per-exercise rest countdowns (`1min 30s`) and pinned form cues right above your set rows.

### 2. Exercise Analytics & Muscle Fatigue Heatmap
* **Progression Charts:** Track **Heaviest Weight**, **Estimated 1RM**, and **Best Set Volume** across 3-month, 6-month, and all-time windows.
* **Green → Red → Black Body Heatmap:** Maps accumulated weekly training stress onto front and back anatomy—transitioning from **Green** (recovered/fresh) to **Red** (high load) to **Black** (peak fatigue).

### 3. AI Training Splits & Allergy-Safe Nutrition
* **Goal-Driven Macro Engine:** Dynamic daily calorie, protein, carb, and fat targets for **Aggressive Cut**, **Cut**, **Maintenance**, **Lean Bulk**, and **Bulk** phases.
* **Allergy & Exclusion Filtering:** Builds structured meal plans with one-tap toggles for **Nut-Free**, **Dairy-Free**, **Gluten-Free**, and custom food exclusions.
* **AI Split Generator:** Creates custom multi-day training routines tailored to your weekly gym frequency and muscle priorities.

### 4. Apple Watch & Fitness Band Sync
* **Wrist Workout Control:** Log weights, reps, rest timers, and heart rate directly from **Apple Watch** or **Wear OS / fitness bands**.
* **Health & Recovery Sync:** Imports daily step counts and sleep metrics to contextualize recovery and energy expenditure.

### 5. Community Arena & Web Dashboard
* **Social Workout Feed:** Share completed sessions, comment on friends' PRs, and copy community routines.
* **Monthly Resetting Leaderboard:** Earn trophies and rank tiers (`Bronze` → `Silver` → `Gold` → `Iron`) on a leaderboard that resets every month.
* **Desktop Analytics View:** Full-screen calendar consistency tracker, weekly volume bar charts, and routine builder.

---

## Brand & Color Tokens

| Role | Token | Value | Usage |
| :--- | :--- | :--- | :--- |
| **Primary Ink** | `Dark Iron` | `#111111` | Anvil logo, primary typography, active buttons & checkmarks |
| **Surface** | `Pure White` | `#FFFFFF` | Cards, workout rows, modal sheets |
| **Muted UI** | `Slate Gray` | `#8E8E93` | Secondary labels, borders, inactive tabs |
| **Fatigue Scale** | `Heatmap` | `#22C55E` → `#EF4444` → `#111111` | Fresh (`Green`) → High Load (`Red`) → Max Fatigue (`Black`) |

---

## Application Architecture

```text
Iron/
├── assets/
│   ├── banner.png                  # Repository header banner
│   ├── showcase.png                # 4-card product feature showcase
│   └── icons/                      # Custom monochrome anvil & UI icon library
├── src/
│   ├── components/
│   │   ├── workout/                # SetRow (W/1/D/F), PlateCalculator, RestTimer
│   │   ├── analytics/              # ProgressionChart, MuscleHeatmap (Green→Red→Black)
│   │   ├── nutrition/              # MacroRings, AllergyFilterPills, MealCard
│   │   └── social/                 # WorkoutPostCard, CommentThread, TrophyBadge
│   ├── screens/
│   │   ├── LogWorkoutScreen        # Active session timer, exercise cards, set logging
│   │   ├── ExerciseDetailScreen    # Summary, History, How-To, Exercise Leaderboard
│   │   ├── NutritionScreen         # AI meal planner, macro targets, allergy settings
│   │   ├── ArenaScreen             # Social feed & monthly-resetting trophy rankings
│   │   └── ProfileScreen           # Calendar streak, volume stats, wearable sync
│   ├── services/
│   │   ├── aiService               # Custom split & allergy-aware meal plan generation
│   │   ├── healthSyncService       # Apple Watch / HealthKit / Wear OS steps & sleep
│   │   └── apiClient               # Auth, workouts, leaderboards, and cloud sync
│   ├── store/                      # Offline-first state management & local cache
│   └── utils/                      # 1RM formulas, barbell plate math, fatigue scoring
├── .env.example                    # Environment variable template
└── README.md
