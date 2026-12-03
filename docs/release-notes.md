# Release Notes

## Project 2 customer delivery - v2.0

## Minimum marketable feature status

| Minimum marketable feature | Status | Release details |
|---|---|---|
| Ingredient tracker | Complete | User-scoped pantry inventory with quantity, unit, expiry date, USDA nutrition import, and nutrition totals. |
| Weekly meal plan provider | Complete | Seven-day preview from saved recipes with expiry-first and pantry-coverage strategies and combined shortfall list. |
| Expiry date tracker | Complete | Expiry status is shown and used to determine which pantry batches are eligible for recipe shopping lists and weekly plans. |
| Meal storing | Complete | Users can save, search, update, and remove recipes and check recipe ingredients against their pantry. |

## New and updated functionality

- Added authenticated pantry, saved recipe, saved weekly plan, and food-search workflows.
- Added USDA FoodData Central search for generic and branded foods and snapshot nutrition import.
- Added recipe shopping-list checks for a selected cooking date.
- Added read-only weekly planning with `EXPIRY_FIRST` and `PANTRY_FIRST` strategies.
- Added GitHub Actions verification and Google App Engine deployment from `main` after verification succeeds.
- Improved pantry quantity controls so the decrement action is disabled when the quantity is below one.
- Improved frontend labels and accessibility text and added guidance for password entry and food search.

## Bug fixes since the last release

- Prevented the pantry decrement control from reducing a quantity below one.
- Added ways to correlate the same foods of different names to prevent the app from not recognizing that ingredients for a meal exist within the pantry.
- Tuned the API polling rate for the USDA food API to reduce API calls.

## Known limitations and defects

The following are known product limitations. They are part of the current behavior and should not be mistaken for confirmed defects:

- Pantry and recipe quantities are compared directly. Units are ignored for matching and are not converted, so users should enter compatible scales.
- The weekly plan is a preview; it does not save the generated plan or deduct pantry quantities.
- The planner may repeat recipes, does not optimize a nutrition target, and does not generate recipes.
- A recipe shopping-list check treats each meal independently and does not deduct stock between separate recipes.
- Imported nutrition facts are saved as a snapshot and are not automatically refreshed when USDA data changes.
- Food search requires a working network connection and a valid USDA API key.
- the nutrition details of the pantry is dependent on food listed in quantity of grams or ounces (other ways of quantifying cause the nutrition details to not be counted).
- The USDA food API has an inherent limit of 1000 API calls per hour. Further expansion of the scope of this app may require the use of a more robust API or new methods of reducing API calls per-user.
