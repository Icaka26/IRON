<div align="center">

  <img src="assets/Image.jpeg" alt="IRON — Forge Your Body. Fuel Your Potential." width="100%" />

  <br />

  <h1>IRON</h1>
  <p><strong>FORGE YOUR BODY. FUEL YOUR POTENTIAL.</strong></p>
  <p>Strength Training • Muscle Analytics • Macro Nutrition</p>

  <p>
    <a href="#getting-started">
      <img src="https://img.shields.io/badge/Platform-iOS%20%7C%20Android-111111?style=for-the-badge&logo=apple&logoColor=white" alt="Platform" />
    </a>
    <a href="#core-features">
      <img src="https://img.shields.io/badge/Sync-Apple%20Watch%20%7C%20Bands-4B5563?style=for-the-badge" alt="Wearable Sync" />
    </a>
    <a href="#core-features">
      <img src="https://img.shields.io/badge/Analytics-Muscle%20Heatmaps-8E8E93?style=for-the-badge" alt="Muscle Heatmaps" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-E5E7EB?style=for-the-badge" alt="License" />
    </a>
  </p>

  <p>
    <a href="#overview">Overview</a> •
    <a href="#core-features">Features</a> •
    <a href="#brand--color-system">Design System</a> •
    <a href="#application-architecture">Architecture</a> •
    <a href="#getting-started">Installation</a> •
    <a href="#roadmap">Roadmap</a>
  </p>

</div>

---

## Overview

**IRON** is a high-contrast monochrome mobile platform that connects **progressive strength logging**, **green-to-red-to-black muscle fatigue heatmaps**, **allergy-aware macro nutrition**, and **wearable recovery tracking** in one unified experience.

Instead of splitting workout logs, macro targets, and sleep/step metrics across disconnected apps, IRON ties your training volume directly to recovery insights and daily nutrition goals.

---

## Core Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Strength &amp; Workout Logger</h3>
      <ul>
        <li><strong>Granular Set Tagging:</strong> Label every row as <code>Warm-up</code>, <code>Working</code>, <code>Drop Set</code>, or <code>Failure</code> to keep progressive-overload volume accurate.</li>
        <li><strong>Built-In Plate Calculator:</strong> Instant per-side barbell plate loadouts for any target weight.</li>
        <li><strong>Live Progressive Overload:</strong> View prior session weights, reps, and volume right inside the active workout logger.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Muscle Intensity Heatmaps</h3>
      <ul>
        <li><strong>Green → Red → Black Spectrum:</strong> Visualizes muscle load from fresh/recovered (<code>Green</code>) to high load (<code>Red</code>) and peak fatigue (<code>Black</code>).</li>
        <li><strong>Primary &amp; Secondary Tracking:</strong> Accounts for both primary movers and synergist muscle groups across the week.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>AI Splits &amp; Allergy-Safe Nutrition</h3>
      <ul>
        <li><strong>Goal-Driven Macro Engine:</strong> Calculates daily calories, protein, carbs, and fats for <em>Aggressive Cut</em>, <em>Cut</em>, <em>Maintenance</em>, <em>Lean Bulk</em>, and <em>Bulk</em> phases.</li>
        <li><strong>Allergy &amp; Exclusion Filters:</strong> Generates structured meal plans excluding specific allergens and unwanted ingredients.</li>
        <li><strong>Custom Split Builder:</strong> Builds multi-day routines tailored to your training frequency and target muscle groups.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Wearables &amp; Monthly Arena</h3>
      <ul>
        <li><strong>Apple Watch &amp; Fitness Band Sync:</strong> Syncs daily steps and sleep duration to contextualize recovery and energy output.</li>
        <li><strong>Social Workout Sharing:</strong> Share completed workouts, personal records, and split templates with friends.</li>
        <li><strong>Monthly Trophy Reset:</strong> Compete on leaderboards with trophies and badges that reset every month.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Brand &amp; Color System

IRON pairs a strict black, grey, and white interface with a green-to-red-to-black fatigue gradient so muscle intensity stands out clearly:

| Role | Token | Value | Usage |
| :--- | :--- | :--- | :--- |
| **Primary Ink** | `Dark Iron` | `#111111` | Anvil logo, primary typography, active controls |
| **Surface** | `Pure White` | `#FFFFFF` | Cards, workout rows, clean backgrounds |
| **Muted UI** | `Slate Gray` | `#8E8E93` | Borders, secondary labels, inactive controls |
| **Fatigue Scale** | `Heatmap` | `Green → Red → Black` | Recovered (`Green`) → High Load (`Red`) → Peak Fatigue (`Black`) |

---

## Application Architecture

```text
Iron/
├── assets/
│   ├── Image.jpeg                  # Repository header banner
│   └── icons/                      # Monochrome UI & anatomical icon set
├── src/
│   ├── components/                 # Plate calculator, heatmap view, set tag badges
│   ├── navigation/                 # Stack & tab navigation
│   ├── screens/                    # Workout logger, nutrition planner, arena, profile
│   ├── services/                   # AI split/meal generator, wearable sync, API client
│   ├── store/                      # Local state & offline persistence
│   └── utils/                      # Macro equations, plate math, volume scoring
├── .env.example                    # Environment variable template
└── README.md
```

---

## Getting Started

### Prerequisites
* **Git**
* **Node.js** (v18+) or **Flutter SDK** *(match to your project stack)*
* **Xcode** (iOS Simulator / device builds) or **Android Studio**

### Installation

1. **Clone the repository**
   ```bash
   git clone [https://github.com/Icaka26/Iron.git](https://github.com/Icaka26/Iron.git)
   cd Iron
   ```

2. **Install dependencies**
   ```bash
   # Replace with your package manager (npm install / yarn / pnpm / flutter pub get)
   npm install
   ```

3. **Configure environment variables**
   ```bash
   cp .env.example .env
   ```
   ```env
   API_BASE_URL=your_backend_url
   AI_PROVIDER_KEY=your_ai_api_key
   ```

4. **Start the app**
   ```bash
   # Replace with your framework's start command (e.g., npx expo start / flutter run)
   npm start
   ```

---

## Roadmap

- [x] Monochrome UI &amp; custom anvil icon system
- [x] Active workout logger (`Warm-up`, `Working`, `Drop Set`, `Failure` tags)
- [x] Barbell plate calculator
- [x] Green-to-red-to-black anatomical muscle fatigue heatmap
- [x] Phase-based macro engine &amp; allergy-aware meal planner
- [ ] Apple Watch &amp; fitness band sleep/step sync
- [ ] Workout sharing &amp; monthly-resetting trophy leaderboards

---

## License

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for more information.
