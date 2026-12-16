# NutriTrack web and desktop feature checklist

This checklist compares the integrated web app (`web/dashboard.html` and its API)
with the Swing app. “Partial” means a desktop screen exists but does not expose the
same complete workflow or fields. The standalone `web/member3.html` demo is called
out separately because it uses local storage instead of the shared backend.

| Web feature | Desktop status | Desktop implementation / gap |
|---|---|---|
| Registration, login, logout, remembered session | Partial | Login/register screens and shared authentication exist; desktop logout is present, but browser session remember behavior is not matched. |
| Food catalog search, sorting, category filtering | Partial | Food Catalog panel supports these; category plus search and result count/filter parity need review. |
| Food create, edit, delete, validation | Partial | CRUD exists and fiber, sugar, saturated fat, and sodium now round-trip through the Swing form/table; internal barcode and nutrition-source fields remain unavailable in that form. |
| Food brand and category selection | Partial | Brand and editable category fields exist; web has richer category list and brand/product workflows. |
| USDA and Open Food Facts search, exact product/brand selection, nutrition autofill | Partial | USDA lookup now fills core and optional nutrient fields; combined provider, exact variant and unit-aware profile workflow remain absent. |
| Serving unit, serving size, quantity conversion and live nutrition calculation | Partial | Food form and calculator use shared Java scaling, but lack web's broad unit conversion/profile behavior. |
| Barcode lookup, saved/scanned products, add missing barcode food | Partial | Manual lookup and saved-product panel exist; web's workflow and actions need direct parity review. |
| Meal Builder, portion scaling, remove draft item, save meal | Partial | Draft removal and separate repeated-food lines are implemented; runtime DB behavior remains to be exercised. |
| Nutrition Calculator: search foods, multiple foods, change quantity/unit, totals and missing-value reporting | Partial | Multi-food add, quantity update, removal, and combined totals now exist using `NutritionService`; alternate-unit conversion and missing-value reporting remain absent. |
| Dashboard: daily totals, meal list, goals and progress | Partial | Daily calories/macros and goals exist; some web overview metrics and user-scoped semantics differ because meal tables are app-wide. |
| Meal history, date selection, totals, delete | Implemented | Meal History panel supports date loading, daily totals and meal deletion. Verify DB behavior in a configured environment. |
| Weekly planner: slots, time changes, food quantities, water, goals, recommendations | Implemented | Weekly Planner panel is backed by the shared PlannerService/DAO. Verify all interactions against web with MySQL. |
| BMI calculation and health context | Implemented | BMI & Health Tracker includes age-aware explanation and reference scale. |
| Weight history: add/edit/delete and chart | Implemented | Weight History panel and WeightTrackingService exist; verify persistence against web. |
| Profile and account management | Partial | Profile and admin panels exist; compare all profile fields, validation and actions with web. |
| Recommendations | Partial | Recommendations/Insights panels exist; compare available web recommendations and calculations. |
| Reports: ranges, daily breakdown, totals, water, CSV export | Partial | Planner reports and desktop report panels exist; verify date range and CSV parity. |
| Nutrition analytics, goals, insights, food comparison | Implemented | Desktop has dedicated panels; some are desktop additions. Check calculations against web where shared. |
| Standalone `member3.html` local-storage demo | Missing by design | This page is explicitly documented as an isolated demo, not an integrated web feature. |

## Work log

- [x] Analyze web pages, API handlers, Swing navigation, services, and data access.
- [x] Meal Builder parity: preserve repeated food lines and remove a selected draft item.
- [x] Food catalog optional nutrient fields: create/edit, USDA autofill, and table display for fiber, sugar, saturated fat, and sodium.
- [x] Compile all Java sources after the desktop changes.
- [x] Run Phase0Verification (5/5), Member1Verification (5/5), Member2Verification (5/5 plus 17/17 in-memory/API checks), PlannerVerification (all checks), Member3Verification (36/36), USDAApiVerification (21 checks), and web nutrition calculator tests (11/11).
- [ ] Compare Food Catalog/provider/unit workflows and implement the next concrete gap.
- [ ] Add alternate serving-unit conversion and missing-value behavior to Nutrition Calculator.
- [ ] Complete remaining partial features one at a time, recording evidence here.
- [ ] Run integrated web and desktop regression checks with MySQL/API configuration.

## Constraints and verification status

The shared `Nutrition` model currently stores calories, protein, carbohydrates,
and fats; `FoodItem` also stores optional fiber, sugar, saturated fat, and sodium.
The web meal builder itself displays and persists the four core totals. Database
and UI parity that depends on MySQL or external USDA/Open Food Facts services
cannot be marked complete based on source inspection alone.
MySQL-backed workflows and interactive Swing behavior were not exercised in this
environment; verification runners used in-memory data where supported.
