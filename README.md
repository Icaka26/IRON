<div align="center">

  <img src="assets/banner.png" alt="IRON — Forge Your Body. Fuel Your Potential." width="100%" />

  <br />

  <h1>IRON</h1>
  <p><strong>FORGE YOUR BODY. FUEL YOUR POTENTIAL.</strong></p>
  <p>Strength Training • Muscle Analytics • Macro Nutrition</p>

  <p>
    <a href="#getting-started">
      <img src="https://img.shields.io/badge/Platform-iOS%20%7C%20Android-111111?style=for-the-badge&logo=apple&logoColor=white" alt="Platform" />
    </a>
    <a href="#roadmap">
      <img src="https://img.shields.io/badge/Status-Active%20Development-4B5563?style=for-the-badge" alt="Status" />
    </a>
    <a href="#wearable-ecosystem-sync">
      <img src="https://img.shields.io/badge/Sync-HealthKit%20%7C%20Wearables-8E8E93?style=for-the-badge&logo=heart&logoColor=111111" alt="Wearable Sync" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-E5E7EB?style=for-the-badge" alt="License" />
    </a>
  </p>

  <p>
    <a href="#overview">Overview</a> •
    <a href="#core-features">Features</a> •
    <a href="#project-structure">Architecture</a> •
    <a href="#getting-started">Installation</a> •
    <a href="#roadmap">Roadmap</a>
  </p>

</div>

---

## Overview

**IRON** is a monochrome, distraction-free mobile platform that connects **progressive strength logging**, **anatomical muscle fatigue heatmaps**, **allergy-aware macro nutrition**, and **wearable recovery metrics** in a single unified experience.

Instead of splitting workouts, nutrition calculators, and step/sleep tracking across disconnected apps, IRON feeds your logged training volume directly into recovery insights and daily calorie targets.

---

## Core Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🏋️ Strength & Workout Logger</h3>
      <ul>
        <li><strong>Granular Set Tagging:</strong> Tag sets as <code>Warm-up</code>, <code>Working</code>, <code>Drop Set</code>, or <code>Failure</code> for accurate volume analytics.</li>
        <li><strong>Built-In Plate Calculator:</strong> Instant per-side barbell plate breakdown for any target load.</li>
        <li><strong>Live Progressive Overload:</strong> View previous session weights, reps, and volume directly inside the active workout logger.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🔥 Muscle Intensity Heatmaps</h3>
      <ul>
        <li><strong>Green → Red → Black Spectrum:</strong> Visualizes real-time muscle activation from fresh/recovered (green) to high load (red) and peak fatigue (black).</li>
        <li><strong>Primary & Secondary Tracking:</strong> Automatically distributes fractional set volume across synergist muscle groups.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🥗 AI Splits & Allergy-Safe Nutrition</h3>
      <ul>
        <li><strong>Phase-Based Macro Engine:</strong> Dynamic targets for <em>Aggressive Cut</em>, <em>Cut</em>, <em>Maintenance</em>, <em>Lean Bulk</em>, and <em>Bulk</em>.</li>
        <li><strong>Allergy Filtering:</strong> Generates meal plans excluding nuts, dairy, gluten, or custom allergens.</li>
        <li><strong>Adaptive Split Builder:</strong> Custom multi-day routines built around your weekly schedule and weak points.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>⌚ Wearables & Monthly Arena</h3>
      <ul>
        <li><strong>Apple Watch & Health Sync:</strong> Automatic step count, heart rate, and sleep tracking to contextualize recovery.</li>
        <li><strong>Workout Sharing:</strong> Share completed sessions, PR milestones, and custom splits with friends.</li>
        <li><strong>Monthly Trophy Reset:</strong> Compete on consistency and volume leaderboards with trophies that reset every month.</li>
      </ul>
    </td>
  </tr>
</table>

---

## Brand & Design System

IRON uses a high-contrast monochrome interface so muscle intensity gradients stand out without visual clutter:

| Role | Token | Hex | Usage |
| :--- | :--- | :--- | :--- |
| **Primary Ink** | `Dark Iron` | `#111111` | Primary typography, anvil mark, active controls |
| **Canvas** | `Pure White` | `#FFFFFF` | Card surfaces, clean backgrounds |
| **Secondary UI** | `Slate Gray` | `#8E8E93` | Borders, metadata, inactive navigation |
| **Heatmap Scale** | `Intensity` | `#22C55E` → `#EF4444` → `#111111` | Recovered (`Green`) → High Load (`Red`) → Max Fatigue (`Black`) |

---

## Project Structure

```text
Iron/
├── assets/
│   ├── banner.png           # Repository header banner
│   └── icons/               # Custom monochrome UI & anatomical SVG icons
├── src/
│   ├── components/          # Plate calculator, muscle heatmap, set tag badges
│   ├── navigation/          # Tab & stack routing
│   ├── screens/             # Workout Log, Nutrition & Macros, Arena, Profile
│   ├── services/            # AI split/meal generator, HealthKit & wearable sync
│   ├── store/               # Local state & offline workout persistence
│   └── utils/               # Macro equations, barbell plate math, volume scoring
├── .env.example             # Environment variable template
└── README.md
