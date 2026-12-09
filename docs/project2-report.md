# Project 2 Report: Gather

## Contents

1. [Introduction and Background](#1-introduction-and-background)
2. [Software Technologies and Tool Rationale](#2-software-technologies-and-tool-rationale)
3. [Requirements and MMFs](#3-requirements-and-mmfs)
4. [Architecture and Design](#4-architecture-and-design)
5. [Design Patterns](#5-design-patterns)
6. [AI-Assisted Implementation and Agentic Workflow](#6-ai-assisted-implementation-and-agentic-workflow)
7. [Testing Strategy, Execution and AI Tool Analysis](#7-testing-strategy-execution-and-ai-tool-analysis)
8. [Deployment and Delivery](#8-deployment-and-delivery)
9. [Challenges and Innovations](#9-challenges-and-innovations)
10. [Project Outcomes and Evaluation](#10-project-outcomes-and-evaluation)
11. [Future Directions](#11-future-directions)
12. [Team Contributions and Professional Presentation](#12-team-contributions-and-professional-presentation)

## 1. Introduction and Background

Gather helps people who plan meals at home keep track of what they have, decide what to cook, and identify what to buy. It brings pantry quantities, expiration dates, nutrition facts, recipes, and weekly planning into one workflow. Its immediate audience is an individual organizing their groceries and saved recipes, and each account has its own persistent records. Remembering available ingredients and expiry dates separately from recipes makes it easy to buy duplicates or let food expire. The project addresses that coordination problem rather than prescribing a diet.

The scope is a browser application with authenticated pantry and recipe management and a seven-day plan preview. It does not generate recipes, convert units, calculate individualized dietary targets, or automatically consume pantry inventory. These boundaries matter when judging the weekly plan. It chooses from recipes the user has saved, not from an unlimited recipe database.

The development of Gather was aided through Jira task tracking, in whidh tasks were created and assigned to team members. The team did not stick to a strict sprint schedule or meeting schedule, but met semi-weekly for the weeks leading to Thanksgiving break, after which the team met a final time to review the application and finalize it before Gather's demo/presentation. During development, Gather's codebase was managed through Git. The main branch of Git was restricted to prevent direct edits and merges to the branch. Team members were required to contribute code by creating a separate branch, submitting a pull request, passing merge criteria, and getting an approval rewiew from a separate team member. After all these steps were met, their separate branch could be merged into the main branch. The merge criteria was enforced to ensure new code did not break existing tests, and was up to date with existing main branch code, preventing merge conflicts.

**Related work** 

[Paprika](https://www.paprikaapp.com/) combines recipe collection, grocery lists, meal planning, and pantry tracking. Its pantry records quantities and expiration dates, and its planner offers day, week, and month views. Its [iOS guide](https://paprikaapp.com/help/v3/ios/) explains that pantry ingredients are automatically unchecked when recipes or plans are added to a grocery list. Gather similarly stores recipes and tracks quantities and expiration dates, but its weekly planner selects from the user's saved recipes using expiry-first or pantry-first priorities and calculates quantity shortfalls across the week. Paprika also supports recipe import and reusable menus, while Gather's planner relies on recipes entered by the user.

[Mealime's meal-planning guide](https://support.mealime.com/article/72-build-a-new-meal-plan) describes a different flow. Users browse or search recipes, select meals, and build a plan that populates a grocery list. Gather also produces a grocery list from planned meals, but its selection uses saved recipes and available pantry stock, including expiration dates. Its current scope is narrower in other respects. It does not provide Mealime's recipe browsing flow or generate a complete daily dietary plan. These comparisons describe the documented features of the products and the current Gather implementation, rather than a controlled usability study.

## 2. Software Technologies and Tool Rationale

For Gather, we kept the Java, Spring Boot, Maven, Firebase, and Google Cloud setup we used for LocalLens in Project 1. We already knew how to build and deploy a web application with these tools, so we could spend more time on the pantry and meal planning features. We added USDA FoodData Central so users could look up a food and fill in its nutrition facts when adding it to their pantry. See the [LocalLens setup](https://github.com/LandonRenaud/cs3300-Group22-project1/blob/a540d7f/README.md) and [Gather install guide](install-guide.html).

Table 1. Main technologies and how we used them in Gather.

| Tool | How we used it | Why we chose it |
|---|---|---|
| Java 21, Spring Boot, and Maven | Java and Spring Boot run the backend. Maven manages dependencies and runs the build and tests. [Build configuration](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/pom.xml) | We were familiar with this setup, and Spring Boot gave us a consistent way to connect frontend requests to each feature. |
| HTML, CSS, and JavaScript | Build the pantry, recipe, and weekly planner views. [Frontend files](https://github.com/LandonRenaud/cs3300-Group22-project2/tree/main/project2/src/main/resources/static) | Spring Boot can serve these files directly, which keeps local setup and deployment simple. |
| Firebase Authentication | Handles email and password sign-in and verifies the user's identity. [Authentication code](https://github.com/LandonRenaud/cs3300-Group22-project2/tree/main/project2/src/main/java/com/cs3300/project2/auth) | Firebase handles account management and password storage for us. |
| Firebase Realtime Database | Stores pantry ingredients, recipes, and saved weekly plans by user. [Database access](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/common/RealtimeDatabaseDocuments.java) | We needed data to persist between sessions and a way to give each user access to their own records. |
| USDA FoodData Central | Provides food search results and nutrition facts for the pantry. [Food data provider](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/food/FoodDataCentralProvider.java) | The available catalog reduced the amount of information users had to enter by hand. |
| JUnit, Spring test support, and JaCoCo | Test backend behavior and measure code coverage. [Test configuration](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/pom.xml) | We could repeat the same checks during development and see which parts of the code needed more tests. |
| Python 3 | Runs black-box HTTP tests against the running application using `urllib` and `json`. See [Section 7](#7-testing-strategy-execution-and-ai-tool-analysis). | The script lets us repeat the same requests and check the responses with Python's standard library. |
| GitHub Actions and Google App Engine | Run automated checks and deploy the application to Google Cloud. [Deployment workflow](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/.github/workflows/proj2_CICD.yml) | This gives the team a consistent build and deployment process when updates reach `main`. |

**AI tools and lessons from Project 1**

We used Codex and ChatGPT during development, and our presentation lists GPT-5.6 Luna as part of the project stack. The team was already familiar with Codex from Project 1. For Gather, we used it to help build the weekly meal planner and support black-box and white-box testing. Codex could work directly with the existing recipe and pantry code that the planner depended on. For white-box testing, we also used ChatGPT to work through which inputs would exercise different branches. JUnit let us check the expected results, and JaCoCo showed which paths the tests reached. See the [weekly planner pull request](https://github.com/LandonRenaud/cs3300-Group22-project2/pull/7) and [test and coverage configuration](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/pom.xml).

One lesson from Project 1 was that we needed to test how features worked together. When we fixed automatic filter refresh in LocalLens, we added an integration test that exercised the search form and map together. In Gather, we followed the same idea by testing how the weekly planner uses recipes, pantry quantities, and expiration dates across several days. We also wrote down the feature requirements, design patterns, and testing expectations so Codex had the same project context when working on different features. See the [LocalLens filter refresh fix](https://github.com/LandonRenaud/cs3300-Group22-project1/pull/22), [Gather planning tests](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/test/java/com/cs3300/project2/mealplan/WeeklyMealPlanServiceTest.java), and [project requirements](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/PROJECT_REQUIREMENTS.md).

## 3. Requirements and MMFs

Functional requirements include account creation and sign-in, user-specific storage, create, read, update and delete operations for pantry items and recipes, expiry reporting, food search and nutrition import, and weekly planning. These requirements are derived directly from Gather's MMFs, with the addition of authentication, which is inherent from the idea of multiple users using this website, meaning that they need access only to their individual data. Non-functional requirements include persistence across restarts, separating user data, keeping service keys off the browser, testability, and deployment as a web application. These requirements are derived from project 2 explicit requirements, like GCP deployment and testing, as well as the aforementioned authentication.

Table 2. MMFs, user stories, acceptance criteria, and implementation status.

| MMF | User story | Acceptance criteria | Status in source |
|---|---|---|---|
| Ingredient tracker | As a user, I want to record what I own so I can see quantities and nutrition. | Add, list, update, delete and adjust ingredients and store quantity, unit and nutrition. | Implemented. See [ingredient service](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/ingredient/IngredientService.java). |
| Expiry tracker | As a user, I want to know what expires soon so I can use it in time and not waste it. | Show status for past, soon, future and missing dates and exclude expired stock on a meal date. | Implemented. See [expiry tracker](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/ingredient/ExpiryTracker.java). |
| Meal storage | As a user, I want to save recipes and see missing ingredients before shopping. | Create, find, edit and delete meals and calculate ingredient shortfalls. | Implemented. See [meal service](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/meal/MealService.java). |
| Weekly meal plan | As a user, I want a week of saved meals matched to my pantry so I can plan purchases. | Choose a start date and strategy, receive seven days and aggregate shortfalls when recipes exist, and avoid consuming saved inventory. | Implemented as preview. See [plan service](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/mealplan/WeeklyMealPlanService.java). |

The scope of ingredient tracking and meal tracking quickly expanded throughout the beginning of Gather's development process. Initially, users had to manually fill out all ingredient information including nutrition. This was magnitudes more tedious than the current implementation. The scope expanded once to include the USDA food nutrition API for ease of ingredient nutrition data. Scope expanded once again when the team noticed that there could be multiple food products which are actually the same food, such as different brands of marinara sauce. This, coupled with the meal tracker, revealed the need for a more robust ingredient tracking system that matches different products to the same food type for the purpose of accurately tracking which meals the user can currently make. Overall, the scope of weekly meal planning and ingredient expiry tracking remained within their original scope, as their implementation did not reveal unexpected interactions.

In general, the team prioritized MMFs in the order of ingredient tracking, expiry tracking, meal tracking, and weekly meal plan generation. While the MMFs may not have been considered complete in this order, the basic functionality of each was completed in this order. This is because, in the order described, each MMF depended on the previous one for its functionality.

## 4. Architecture and Design

Figure 1 shows how the browser sends JSON requests to the Spring Boot backend, which applies application rules and communicates with external services. Firebase Authentication verifies identity, and database requests use the ID token to access collections under `/users/{uid}/`. The USDA provider maps food search results into application nutrition objects. Saved nutrition is a snapshot that does not require a fresh lookup whenever the pantry is viewed. See the [API helper](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/resources/static/api.js) and [database access](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/common/RealtimeDatabaseDocuments.java).

Figure 1. System architecture.

![System architecture showing the front end, back end, and external services](images/System%20Architecture.png)

As shown in Figure 2, merging a branch into `main` produces a push event. GitHub Actions runs Maven verification and deploys to App Engine Standard if verification succeeds.

Figure 2. Deployment workflow.

![Deployment pipeline and Google Cloud services](images/Deployment.png)

Figure 3 traces ingredient creation. The backend verifies the signed-in user's token, creates and stores the ingredient, and returns a response so the browser can refresh the pantry.

Figure 3. Ingredient creation sequence.

![Sequence of requests when a user adds an ingredient](images/ingredient%20sequence.png)

**Design decisions and alternatives** 

The following comparisons evaluate the implementation and plausible alternatives. They do not assert that the team formally considered every alternative during development.

The team chose Spring Boot partly because of its familiarity with Java and the framework, allowing it to focus on Gather's features. Alternatives include [FastAPI](https://fastapi.tiangolo.com/features/), which generates interactive API documentation from Python type annotations, and [Django](https://docs.djangoproject.com/en/6.1/ref/contrib/admin/), which provides an administrative interface. Those features could have helped with API exploration or administration, but moving to a Python framework would have introduced a different language and framework to the project that the team was not familiar with, so we ultimately decided to stick with Springboot and Java.

Gather groups classes by feature and separates controllers, services, and repositories. A simpler alternative would place logic and database calls directly in controller classes, reducing the number of classes. The chosen structure makes the code's logic easier to locate and test independently as pantry, meal, and planning behavior interact, though it adds layers to trace when following a request.

Firebase handles authentication and persistent storage, while USDA FoodData Central supplies food and nutrition data. Using a different food API could potentially improve the website's functionality, or even eliminate the tediousness of adding ingredients. We ultimately stuck with the USDA API because it was free and had a good API rate limit compared to other free nutrition APIs. GCP was also required by the project, meaning the team already had a Firebase API integration with the required platform host.

Singleton clients, factories, and meal-selection strategies address shared HTTP access, consistent object creation, and different planning priorities. Creating clients as needed, constructing objects directly, and using conditional selection logic could result in fewer classes, though creation rules and selection logic could become duplicated. Factories add classes and spread functionality between more files within the code base that developers must follow when tracing object creation, decreasing overall readability. The strategy design also adds structure, and the current planner accepts the `PlanningStrategy` enum directly, so adding a policy requires changing existing code, but is ultimately a benefit, as it centrallizes all points of adding new planning strategies, increasing maintainability and extensibility.

JUnit and Spring testing support, in-memory repositories, and test stores provide repeatable checks of rules and API behavior without relying on live Firebase for every test. Testing only through the deployed website would exercise the full system, but individual failures would be harder to isolate and external services would need to be available. Automated checks provide feedback during development, while deployed system checks remain necessary to assess the full integration.

## 5. Design Patterns

**Singleton**

Gather needs a shared HTTP transport for repeated Firebase and USDA requests. The singleton pattern provides one client instance for each service, keeping transport creation and configuration in one place.

[FirebaseClient](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/common/FirebaseClient.java) and [FoodDataCentralClient](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/food/FoodDataCentralClient.java) use a private constructor, a static holder, and `getInstance()` to share one HTTP transport per class. The shared transport can reuse connections and keeps client configuration centralized. The tradeoff is that global access can make substitution and isolated testing harder.Despite the tradeoff, singleton gives greater control of the API access points, allowing future API rate limiting to reduce cost or prevent the likelihood of API usage rates being hit.

Figure 4 shows the Firebase singleton. The nested holder creates the instance on first access, and Spring configuration exposes its HTTP transport to the Firebase services.

Figure 4. Firebase singleton participants.

![Class diagram of Firebase singleton participants](images/firebase-singleton.drawio.png)

**Factory**

Gather creates ingredients, meals, and plans from user input that must follow consistent rules. Factories centralize that validation and object creation so services do not each need to repeat it. When a creation rule changes, the team can update it in one place and apply it consistently wherever that factory is used. It also massively simplifies testing, as all behavior for creating objects exist in the factory class, meaning that only the factory needs to be tested to ensure the propper creation of objects.

[IngredientFactory](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/ingredient/IngredientFactory.java) normalizes names and units, checks quantities and provides defaults. [MealFactory](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/meal/MealFactory.java) validates and merges recipe lines, and [MealPlanFactory](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/mealplan/MealPlanFactory.java) assembles days and shopping totals. Central creation rules reduce duplication and make valid objects more consistent. 

Figure 5 shows the ingredient factory as one example. The service passes request data to the factory, which validates it and creates an ingredient for the service to save.

Figure 5. Ingredient factory participants.

![Class diagram of ingredient factory participants](images/ingredient-factory.drawio.png)

**Strategy**

Weekly planning needs to choose meals according to different priorities. The strategy pattern separates that choice from the pantry allocation process, allowing expiry-first and pantry-first selection to share the same planning service.

[MealSelectionStrategy](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/mealplan/MealSelectionStrategy.java) defines selection over evaluated candidates. [PlanningStrategy](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/mealplan/PlanningStrategy.java) implements expiry-first and pantry-first ordering, while [WeeklyMealPlanService](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/mealplan/WeeklyMealPlanService.java) evaluates candidates and invokes `select`. The policies express different priorities without duplicating stock allocation. This pattern makes extending the meal planner with additional planning algorithms straightforward, as the a developer can simply add a new algorithm to PlanningStrategy.java. The downside is that strategy can never truly be implemented in our current software architecture because to add a new meal planning algorithm requires a UI update to give users the option to select it, meaning the design pattern doesn't fully eliminate the need to modify code in multiple areas of the code base.

Figure 6 shows how the planner passes evaluated candidates to the selected enum value. Both selection policies implement the same interface, while the service currently accepts the enum directly.

Figure 6. Meal selection strategy participants.

![Class diagram of meal selection strategy participants](images/meal-selection-strategy.drawio.png)

## 6. AI-Assisted Implementation and Agentic Workflow

Our team used AI to help develop and test Gather. The code still had to fit our requirements, pass automated checks, and go through a pull request before joining the main branch. Our earlier [Agentic AI Workflow Report](https://gtvault.sharepoint.com/sites/CS3300Group22/Shared%20Documents/General/Group_22_Agentic_AI_Workflow_Report.docx) is stored in the team's shared folder and requires access to the course team.

The examples below show how we used task instructions, AI-generated changes, testing, and human feedback during development.

### Example 1: Connecting expiration dates to shopping lists

On November 21, we asked Codex to check what still needed development, complete one important part, and create a PR on a suitable branch. We also asked it to check our previously shared project plan. This helped keep the task tied to our four MMFs.

Codex identified a gap between the expiry tracker and meal storage: a shopping list could count expired ingredients as available. It added a cooking-date field and updated the backend to exclude food that would already be expired on that date. It also prevented the same stock from being counted twice within one recipe. For example, if a recipe needs three eggs and the pantry has five expired eggs and one usable egg, the result is two eggs to buy.

The development run passed 91 JUnit tests and 13 frontend scenarios using a simulated API. These checks covered date boundaries, decimal quantities, repeated ingredients, and old responses arriving after the user changed the cooking date. The result was [PR #14](https://github.com/LandonRenaud/cs3300-Group22-project2/pull/14). This was a useful AI-assisted change because it connected existing features and checked their behavior together. The local checks did not test a live Firebase connection.

### Example 2: Saving weekly plans and handling a failed deletion

We then asked Codex to complete the next important part. It found that the weekly plan was only a temporary preview and added saving, reopening, and deleting plans. Each saved plan keeps a snapshot of the week's meals and shopping list, so later edits to recipes or pantry items do not change it. Saving or deleting a plan does not change the pantry quantity.

The first version needed a correction. During browser testing, Codex found that refreshing the saved-plan list during a delete request could leave a button disabled if deletion failed. It corrected the recovery logic and repeated the browser checks. This showed why testing only a successful save and reopen was not enough.

We also narrowed the PR scope by asking Codex to include only important files and leave out unnecessary changes. It removed optional README and comment-only edits, leaving 14 feature and test files. After updating the branch with the latest main, the recorded run passed 108 JUnit tests and 26 Chromium scenarios with a simulated API. [PR #15](https://github.com/LandonRenaud/cs3300-Group22-project2/pull/15) contains the saved-plan feature. The follow-up instruction kept the PR focused on the feature, while Codex made the code changes and ran the checks.

### Example 3: Adding authentication and persistence tests

On December 1, we asked Codex to review the Project 2 requirements and identify remaining work. The review found that the core features were present, but some important behavior was not directly covered by the existing tests. The normal test profile disabled the authentication filter, and several tests used in-memory repositories instead of the Firebase repository code. We asked Codex to develop the proposed tests and put the work into separate PRs.

Codex added 30 authentication and session cases in [PR #22](https://github.com/LandonRenaud/cs3300-Group22-project2/pull/22). These covered protected requests, user-context cleanup, login and token handling, and provider failures. It added 13 ingredient and meal persistence cases in [PR #23](https://github.com/LandonRenaud/cs3300-Group22-project2/pull/23), covering saved fields, updates and deletes, and records with the same ID under different users. Both PRs added tests without changing production code.

The tests used mocked HTTP responses and storage. They exercised the application's authentication and persistence logic, but did not verify live Firebase rules or an actual server restart. This distinction mattered when deciding what the passing tests proved.

### Results and lessons

In these sessions, Codex could inspect related files, implement a change across the frontend and backend, run checks, and revise a failed case. Human input set the task, pointed it back to the project requirements, and corrected the scope. The saved-plan example also showed a limitation: working feature code could still have a failure-state bug that needed another test and revision.

The recorded results give concrete quality checks: 91 JUnit tests and 13 frontend scenarios for PR #14, 108 JUnit tests and 26 browser scenarios for PR #15, and 43 new regression cases across PRs #22 and #23. These are results from those development runs, not a new test run for this report. We did not record comparable manual-only implementation times for these tasks, so these results do not establish a percentage of time saved or show that AI produced fewer defects. For our project, these examples support using AI together with clear requirements, focused PRs, automated tests, and human review.

## 7. Testing Strategy, Execution and AI Tool Analysis

### Test Strategy

We used white-box tests to check internal logic and controller behavior, and black-box tests to check observable behavior through HTTP requests or the browser. AI assisted with designing and writing some cases; the team reviewed the expected results and actual responses. The test plan distinguishes earlier team results from a later local run so the results are not treated as one test session.

#### Whitebox Testing
JUnit was used for unit and integration tests. Unit tests called the weekly planner and controller methods directly. Integration tests used Spring MockMvc to send requests and check HTTP status codes and JSON values.

#### Blackbox Testing
For the added HTTP cases, a Python 3 script used `urllib` and `json` to send requests to a local Spring Boot application running on Java 21 and check status codes and response values. The launcher used the existing in-memory test profile; each added case created and removed its own data. Unless a case specified otherwise, the test date was November 22, 2026. The earlier browser cases required the live app and, where noted, Firebase or USDA configuration.

### Test Cases and Outcomes

#### Whitebox Testing

Table 3a. White-box test cases and outcomes.

| Test | Type | Purpose and result | AI use recorded in the test plan |
|---|---|---|---|
| 1. Latest valid weekly-plan start date | Unit | A plan starting December 25, 9999 covers seven days through December 31; a December 26 start is rejected. Passed. | The case was not generated by AI. |
| 2. Expiration during a weekly plan | Integration | Stock is eligible on its expiration date, then excluded on later plan days. The response uses 1 cup on day one, 0 on day two, and lists 6 cups to buy. Passed. | AI-generated. |
| 3. Candidate evaluation does not consume unselected stock | Unit | Two recipes compete for 1 cup of rice. Evaluating the unselected recipe does not reserve the rice; the selected plan uses 1 cup and reports 6 cups to buy over the week. Passed. | Handwritten; AI also generated the case. |
| 4. Unknown planning strategy | Integration | A request using `strategy=UNKNOWN` returns HTTP 400. Passed. | Handwritten; AI also generated the case. |
| 5. Registration controller response | Unit | `AuthController.register()` returns the mocked identity-service response and invokes the service with the supplied credentials. Passed. | Generated with GPT-6.2 Sol. |
| 6. Login controller response | Unit | `AuthController.login()` returns the mocked identity-service response and invokes the service with the supplied credentials. Passed. | Based on test 5; no separate AI use recorded. |

#### Blackbox Testing

Table 3b. Earlier black-box test cases and outcomes.

| Tests | Scenario | Earlier reported result and scope |
|---|---|---|
| 1-2 | Account creation/sign-in, invalid credentials, and unauthenticated access | Signup/login worked; invalid credentials showed an error; unauthenticated access was redirected to login. These scenarios require a configured live app and Firebase account. |
| 3 | Pantry inventory and persistence | Ingredient fields and quantity changes appeared to persist after reload/sign-in. |
| 4 | USDA nutrition search | Nutrition information and details appeared for a selected food. Requires a valid USDA key and network access. |
| 5 | Expiry-status boundaries | Pantry labels matched the tested expiry dates. |
| 6 | Saved-meal shopping needs by cooking date | On the batch's expiry date, 1 egg was on hand and 2 needed; on the following day, all 3 were needed. Inventory remained unchanged. |
| 7 | Seven-day planning | A weekly preview was generated, and changing priority affected meal selection. |
| 8 | Per-user data scope | The earlier test reported each account saw only its own ingredients and meals. The later added HTTP suite did not independently verify live account isolation. |

The 14 added AI-assisted black-box cases (tests 9-22) were run locally on November 22, 2026. All 14 passed in the corrected run:

Table 3c. Added AI-assisted black-box test cases and outcomes.

| Test | Behavior checked | Actual result |
|---|---|---|
| 9 | Repeated recipe ingredient lines cannot reuse the same pantry stock; checked with matching and different unit labels. | Total need was 6 eggs and shortfall was 2 in both cases. |
| 10 | Ingredient names match without case sensitivity; units are ignored, with no conversion. | 2 on hand and 1 to buy. |
| 11 | Undated pantry ingredients remain eligible. | 2 on hand and 1 to buy. |
| 12 | Decimal shopping quantities avoid binary-subtraction artifacts. | 0.2 kg on hand and 0.1 kg to buy. |
| 13 | Invalid and out-of-range cooking dates are rejected. | Dates `2026-02-30`, `0000-01-01`, and `10000-01-01` each returned HTTP 400. |
| 14 | Empty plans and recipes containing only zero-quantity ingredients. | Both responses had empty `days` and `shoppingList` arrays. |
| 15 | Pantry quantities are allocated at most once across the week. | Seven days used 2 pantry eggs total and listed 5 to buy. |
| 16 | Expiry is checked separately for each plan day. | Stock expiring on the start date was used only on day one; daily allocation was `[1,0,0,0,0,0,0]`, with 6 to buy. |
| 17 | Default strategy and repeated requests. | Calls with omitted strategy matched explicit `EXPIRY_FIRST` and each other. |
| 18 | Missing or invalid weekly-plan parameters. | Missing start date, impossible date, and unknown strategy each returned HTTP 400. |
| 19 | Shopping checks and weekly previews do not mutate pantry or saved meals. | Before/after data matched for both planning strategies; 8 eggs remained. |
| 20 | Weekly shortfalls aggregate matching recipe lines and omit covered ingredients. | One Eggs/item row showed 21 to buy; covered rice did not appear. |
| 21 | The two strategies apply different priorities. | `EXPIRY_FIRST` selected the recipe using earlier-expiring stock; `PANTRY_FIRST` selected the fully covered recipe. |
| 22 | Numeric totals beyond the supported range are rejected. | Shopping-list and weekly-plan calculations each returned HTTP 400. |

The initial check for test 9 incorrectly expected two output rows for duplicate recipe lines. Reviewing the response showed that the application correctly combined those lines, so the check was corrected to verify total need and shortage. The corrected run had no confirmed application bugs. Its 14 passing cases measure completion of those scenarios, not full application or code coverage. Results were saved, and temporary test data was removed.

#### Outcome
Execution and coverage: On December 8, 2026, `mvn -o --batch-mode --no-transfer-progress verify` completed successfully on the local checkout: 184 tests, 0 failures, 0 errors, 0 skipped. JaCoCo reported 699 of 797 lines covered (87.7%) and 319 of 451 branches covered (70.7%) across the 72 analyzed classes. These figures describe this local automated run and instrumented code, not deployed system coverage or proof of defect absence. The initial wrapper attempt could not write to its cache, so installed Maven and cached dependencies were used offline. These results cover the automated test suite; they do not establish production system test results. [Maven configuration](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/pom.xml).

### AI Tools in Testing

#### Whitebox Testing
Codex assisted with writing test cases to increase code coverage and verify manually written test cases.

#### Blackbox Testing
Codex helped generate the cases and a Python script. Codex turned written requirements into test cases and helped write a repeatable HTTP script. It helped identify less obvious inputs and review responses.

### Comparative Analysis

Table 3d. Comparison of traditional and AI-assisted testing.

|  | Traditional Testing | AI-Assisted Testing |
| --- | --- | --- |
| Development Time | Not recorded  | Development time was not measured. The final run took about 0.114 seconds, including data setup and cleanup after server startup  |
| Defects Found | Existing cases passed; no earlier defect count was provided  | No confirmed application bugs in the additional run. One incorrect test check was corrected |
| Coverage              | Authentication, access, and expiry labels without AI                                                              | 14 additional HTTP cases were executed and passed                                                                                             |
| Edge Cases Caught              | Includes invalid credentials and expiry-status boundaries               | Adds decimals, repeated ingredients, invalid dates, empty plans, stock allocation, and overflow              |
| Ease of Writing and Maintaining Tests                               | Manual cases are easy to follow but need the same account, data, and setup for another run. Complete code coverage is difficult due to the size of the codebase               | The script reuses request, checking, and cleanup steps. Endpoint or requirement changesstill need updates               |


## 8. Deployment and Delivery

The application uses Java 21 on App Engine Standard as described in [app.yaml](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/app.yaml). The [workflow](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/.github/workflows/proj2_CICD.yml) checks out code, sets up JDK 21, runs Maven `verify`, and, for a push to `main` after successful tests, authenticates to Google Cloud using Workload Identity Federation and deploys on App Engine.
GitHub Actions variables specify the project, identity provider and deployment account. GitHub secrets supply Firebase configuration (Database URL and API) and FDC API key as application environment variables.

Repository: [Repository](https://github.com/LandonRenaud/cs3300-Group22-project2)
Live URL: [Deployed Application](https://cs3300-project2-514222.ue.r.appspot.com/)
Release: [v2.0 Release](https://github.com/LandonRenaud/cs3300-Group22-project2/releases/tag/v2.0)

## 9. Challenges and Innovations

A concrete design challenge is allocation across a whole week. Using the same pantry quantity for every day would understate purchases. The planner evaluates candidates on copies, then deducts the selected meal's stock from its working copy for later days, while leaving the database unchanged. It allocates eligible earlier-expiring batches first. See [WeeklyMealPlanService](https://github.com/LandonRenaud/cs3300-Group22-project2/blob/main/project2/src/main/java/com/cs3300/project2/mealplan/WeeklyMealPlanService.java) and its tests.

Nutrition integration has a different constraint: external records have their own descriptions and measurement basis. The app preserves the user's search phrase as the pantry name, records source and basis, and stores nutrition snapshots. This helps matching while preserving provenance, but does not solve synonyms or unit conversion. The implementation's separate generic and branded searches and timed caches reduce repeated lookups, while a server outage or API quota can still interrupt new searches.

Another limitation is meal-list refresh: the browser requests a shopping list per meal and waits for the cards. Each calculation reads the meal and pantry. The team observed a repeatable delay around seven meals; the cause is not yet established by timing evidence. This architecture is a useful performance investigation target, not proof of a particular bottleneck.

## 10. Project Outcomes and Evaluation

Table 4. Outcomes against the four original MMFs.

| Objective | Status |
|---|---|
| Ingredient Tracker | Implemented |
| Weekly Meal Plan Provider | Implemented |
| Expiry Date Tracker | Implemented |
| Meal Storing | Implemented |

**Ingredient Tracker**
_As a user, I want to record what I own so I can see quantities and nutrition._
Our application shows the user what items they have on hand and nutrition facts for those items. A test with 500g of rice at 360kcal per 100g successfully passes and displays the expected value of 1800kcal. It also allows for the user to easily add and remove pantry items through a simple GUI. Users are able to enter a food name, quantity, unit, and optional expiration date. This is verified in our API test, which submits a request to add 12 eggs.

**Weekly Meal Plan Provider**
_As a user, I want a week of saved meals matched to my pantry so I can plan purchases._
Our application generates 7 consecutive days of meals alongside a shopping list for needed ingredients, with two priority options (expiry v. pantry items). Users are able to save and reopen a plan at any time. In one test, the planner generated 7 omelets, each containing 2 eggs. With only 3 eggs in the pantry, it properly allocated those 3 eggs and then added the remaining 11 onto a shopping list for the user.

**Expiry Date Tracker**
_As a user, I want to know what expires soon so I can use it in time and not waste it._
Our application displays expiry badges and counts. The weekly planner also checks expiry by day. One test generated ingredients with varying expiry dates, and verified that expiry dates from 0-3 days are marked "expiring soon", dates >3 days marked "fresh", and dates in the past marked "expired". 

**Meal Storing**
_As a user, I want to save recipes and see missing ingredients before shopping._
Our applications has a GUI that allows for users to add recipes, where they can add a name, ingredient quantities, and a optional cooking note. For ingredients, users can either select them from their pantry or look them up. Any ingredient that is missing will be added to a shopping list for the user. One test included a recipe that required 3 eggs. The pantry included 2 eggs, both with differing expiration dates. Based on the cooking date, the shopping list updated to either require 1, 2, or 3 eggs.

**AI Effectiveness**
Overall, AI was very effective towards reaching these goals. Many of these tasks were implemented properly, with minimal redirection and reprompting. However, there were some cases where the AI misinterpreted what was wanted, and required reclarification on the scope of the task.

## 11. Future Directions
Our team has 3 main future enhancement proposals that are being discussed.

1. Implementing a way for users to quickly batch add ingredients into their pantry. This was a feature that was brought up multiple times after the live demonstration, since manually adding every pantry ingredient is a repetitive and tedious process. In order to address this, our team is looking into implementing a receipt scanning functionality, and potentially even a pantry scanning functionality using image recognition.

2. Implementing more variety in meal plan generation. Currently, our meal plan generation functionality is limited in the sense that it is deterministic, meaning it will always choose the same meals when offered the same ingredients / priority. This leads to repetitive meal planning, which is something users do not want. Our team is looking into updating our meal generation functionality to incorporate some sort of fatigue/repetitiveness factor that can be updated by users.

3. Finding a way to normalize quantities. One issue we currently have is that a mismatch in units may lead to undesired behavior. Our application currently does not have the capability of converting similar units. For example, our application will think the user does not have the necessary ingredients if a user has 1kg of flour in their pantry and wants to cook a recipe that needs 500g of flour. Another issue we have is that units like "1 egg" do not properly convert either. Our team is looking into adding in conversion tables, and developing automatic conversion in recipe lookup/generation.

For future AI use, our team wants to look more into implementing an AI native SDLC. We believe this automation would make our workflow much more efficient, and are planning on running efficiency tests to compare our current approach with.

## 12. Team Contributions and Professional Presentation

Table 5. Team member contributions.

| Team member | Main contributions (features, components, documents) |
|---|---|
| Landon Renaud | Github actions CICD & branch protection, Firebase and USDA API integration, base UI design, ingredient tracking and meal tracking, report sections 1, 3, 4, 5, 7 |
| Renkai Chen | Testing, UI improvements, report sections 9, 10, 11 |
| Kevin Chen | Documentation, whitebox testing, presentation slides, audience participation questions and answers  |
| Lijie Liu | Weekly meal planning and shopping lists, cooking-date-aware ingredient checks, saved weekly plans, authentication and persistence regression tests, and Section 6 of the project report |
| James Tan | Initial ingredient tracking and meal storage, expiry date tracking, meal plan factory, Firebase and USDA singleton clients, MockMvc tests for the food API, and Section 2 of the project report |
| Sergio Chavez | code comments, nutrition UI changes |
