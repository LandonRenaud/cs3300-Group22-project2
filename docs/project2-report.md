# Project 2 Report

## Project description

The Meal Planning and Grocery Organizer is a web application that helps a signed-in user track pantry inventory, expiration dates, and nutrition information; save recipes; and plan meals and shopping from ingredients already on hand. The project is built with Java 21 and Spring Boot. Its browser interface is served by the backend, Firebase provides email/password authentication and persistent user-scoped storage, and USDA FoodData Central supplies food search and nutrition details.

## Release summary

This is the Project 2 customer-delivery release candidate. The four minimum marketable features are implemented in the current source tree and have corresponding JUnit coverage in the repository. See the [Release Notes](release-notes.html) for feature status, changes, and known limitations. The v2.0 release tag and live GCP URL are repository/deployment details that must be supplied when the release is published.

## Minimum marketable features

| Feature | Status | What it provides |
|---|---|---|
| Ingredient tracker | Complete | Create, view, update, delete, and adjust pantry ingredients; store quantity, unit, expiry date, and nutrition information. |
| Weekly meal plan provider | Complete | Generate a seven-day read-only plan from saved recipes using expiry-first or pantry-coverage priorities, with a combined shopping list. |
| Expiry date tracker | Complete | Show ingredient expiry status and use eligible dates when calculating pantry coverage and plans. |
| Meal storing | Complete | Save, search, edit, and delete recipes for later reference; calculate recipe shopping shortfalls against pantry stock. |

## Main user flow

1. Create an account or sign in with an email address and password.
2. Add ingredients directly or search USDA FoodData Central and import a selected food's nutrition facts.
3. Record inventory quantity and optional expiry date. Review expiry and nutrition information in the pantry.
4. Save recipes with ingredient quantities.
5. Review an individual recipe's shopping list for a chosen cooking date, or generate a weekly plan from saved recipes and current pantry stock.

The app does not generate new recipes. A weekly plan is a preview and does not save itself or deduct inventory.

## Architecture and design patterns

The Spring Boot application is organized by feature under `com.cs3300.project2`:

- `auth` handles Firebase account operations and verifies ID tokens for authenticated API access.
- `ingredient` contains pantry models, factories, services, repositories, and expiry/nutrition behavior.
- `meal` contains recipe models, factories, services, repositories, and shopping-list calculations.
- `food` integrates with USDA FoodData Central for search and food details.
- `mealplan` contains saved weekly plans, weekly plan generation, and planning strategies.
- `common` contains shared Firebase configuration, user context, database access, clock configuration, and API error handling.

The code uses the required patterns as follows:

- **Singleton-style shared services:** Spring manages application components such as services, repositories, Firebase clients, and factories as singleton-scoped beans by default. There are no hand-written global Singleton classes; dependency injection controls the shared instances.
- **Factory:** `IngredientFactory`, `MealFactory`, `MealPlanFactory`, and `SavedWeeklyMealPlanFactory` create domain objects from input data.
- **Strategy:** `MealSelectionStrategy` defines the selection behavior; `PlanningStrategy` implements `EXPIRY_FIRST` and `PANTRY_FIRST`.

## Data, authentication, and external services

Firebase Authentication supports email/password registration, login, and token refresh. API requests that access user data require the signed-in user's Firebase ID token. The backend uses that identity to scope Realtime Database paths beneath `/users/{uid}/`. Ingredients, meals, and saved weekly meal plans are stored under that user path in the `ingredients`, `meals`, and `savedMealPlans` collections, so users have separate persistent data.

Realtime Database rules must deny root-level access and allow reads/writes only for an authenticated user whose UID matches the path UID. The backend sends the ID token with each database REST request. Firebase settings and the USDA API key are read server-side from environment variables; they are not embedded in browser JavaScript.

USDA FoodData Central provides generic and branded food records. Nutrition facts imported into pantry ingredients are stored as a snapshot with the source and basis, so later app use does not require a live lookup for those saved facts.

Food search shows generic records before branded products, separates branded results, waits 700 ms after typing stops, and caches repeated searches and details server-side. The pantry keeps the user's search phrase as the ingredient name and records the selected USDA description and food ID as nutrition provenance. Recipe ingredient entry uses the same autocomplete; a pantry ingredient can also be selected to copy its name and unit.

## API overview

The browser app uses these API route groups:

| Route | Purpose |
|---|---|
| `/api/auth` | `POST /register`, `POST /login`, `POST /refresh`, and authenticated `GET /me`. |
| `/api/ingredients` | `GET` list, `GET /nutrition`, `GET /expiry`, `GET /{id}`, `POST`, `PUT /{id}`, `PATCH /{id}/quantity`, and `DELETE /{id}`. |
| `/api/meals` | `GET` list/search (optional `q`), `GET /{id}`, `GET /{id}/shopping-list` (optional ISO `onDate`), `POST`, `PUT /{id}`, and `DELETE /{id}`. |
| `/api/foods` | `GET /search` (optional `q`) and `GET /{foodId}` for FoodData Central search and details. |
| `/api/meal-plans/weekly` | `GET /weekly` with required ISO `startDate` and optional `strategy` (`EXPIRY_FIRST` by default or `PANTRY_FIRST`). |
| `/api/meal-plans/saved` | `GET` list, `GET /{id}`, `POST`, and `DELETE /{id}` for saved weekly plans. |

Most API routes require authentication; registration, login, and token refresh are the entry points used to establish an authenticated session. API inputs and date formats are described in the relevant controller classes in `project2/src/main/java/com/cs3300/project2`.

## Shopping-list and weekly-plan responses

`GET /api/meals/{id}/shopping-list?onDate=YYYY-MM-DD` returns each recipe line's `needed`, `onHand`, and `toBuy` quantities. If `onDate` is omitted, the app uses today's date from its configured clock. Dates must be valid ISO calendar dates from year 0001 through 9999. For each line, `onHand` is eligible pantry stock remaining before that line; earlier lines in the same recipe cannot reuse it. For example, if a recipe needs 3 eggs and there is 1 eligible egg plus 5 expired eggs, it reports 1 on hand and 2 to buy. Expiring-today stock is available for a plan checked on that date and not the following day. Unrepresentable pantry totals and invalid dates are rejected with HTTP 400.

`GET /api/meal-plans/weekly?startDate=YYYY-MM-DD&strategy=EXPIRY_FIRST` returns `startDate`, the selected `strategy`, seven `days` (each with its date, selected meal, and ingredient allocations), and a `shoppingList` containing only shortfalls aggregated by ingredient name and unit. Allocations include `needed`, `fromPantry`, and `toBuy`. When there are no usable saved recipes, the response contains empty lists. Invalid parameters and unrepresentable weekly quantity totals return HTTP 400.

## Planning and inventory rules

- Pantry matching compares ingredient names without case sensitivity and ignores units. Quantities are compared directly, without unit conversion; matching recipe and pantry quantities should use compatible scales.
- Expiry dates are eligible through the expiry date itself. Expired batches are excluded; batches expiring on the selected cooking date and undated batches remain eligible.
- A saved-recipe shopping-list check treats each recipe independently and does not deduct inventory.
- Weekly planning allocates each pantry quantity at most once across the seven days and consumes earlier-expiring eligible batches first. Recipes may repeat. The plan is a preview and leaves stored inventory unchanged.
- `EXPIRY_FIRST` prioritizes earliest-expiring usable stock and then pantry coverage. `PANTRY_FIRST` prioritizes average fulfilled fraction of recipe ingredient lines and then expiry. Stable tie-breakers prefer less repetition and then meal name and ID.
- The planner does not optimize a nutrition target, create recipes, convert units, or produce a full daily dietary plan. Recipe quantities describe one preparation of each saved recipe.

## Testing

The repository contains JUnit tests for authentication, Firebase client behavior, food search/provider/mapping, ingredient and expiry behavior, meal and shopping-list behavior, factories, repository adapters, controllers, and weekly planning. The continuous integration workflow runs `bash ./mvnw --batch-mode --no-transfer-progress verify` with Java 21 on pushes and pull requests. Tests use test-profile in-memory repositories and mocked/exchange-tested external-service clients; they do not require live Firebase or USDA credentials.

To run the suite locally, follow the [Install Guide](install-guide.html) and run `./mvnw verify` from `project2` (Windows: `./mvnw.cmd verify`).

## Deployment

The GitHub Actions workflow `.github/workflows/proj2_CICD.yml` runs verification for pushed branches and pull requests to `main`. A push to `main` deploys the app to Google App Engine after tests pass. The workflow uses GitHub Actions variables `GCP_PROJECT_ID`, `GCP_WORKLOAD_IDENTITY_PROVIDER`, and `GCP_DEPLOY_SERVICE_ACCOUNT`, and secrets `FIREBASE_WEB_API_KEY`, `FIREBASE_DATABASE_URL`, and `FDC_API_KEY`. See the [Install Guide](install-guide.html) for configuration and setup details.

## Project links

- [Install Guide](install-guide.html)
- [Release Notes](release-notes.html)
- [Source repository](https://github.com/LandonRenaud/cs3300-Group22-project2)
- Live GCP URL: **Add the deployed URL before submission.**
