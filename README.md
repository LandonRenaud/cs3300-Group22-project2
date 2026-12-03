# Project 2: Gather - A Meal Planning and Grocery Organizer

This project is a web application for organizing pantry ingredients and saved recipes. It tracks quantities and expiration dates, stores nutrition information, and creates weekly meal previews and shopping lists using the user's pantry. The application uses a Java 21 Spring Boot backend, a browser-based interface, Firebase Authentication, Firebase Realtime Database, and USDA FoodData Central.

## Project links

- [GCP Deployed Website](https://cs3300-project2-514222.ue.r.appspot.com/)
- [Project 2 Report](https://landonrenaud.github.io/cs3300-Group22-project2/project2-report.html)
- [Install Guide](https://landonrenaud.github.io/cs3300-Group22-project2/install-guide.html)
- [Release Notes](https://landonrenaud.github.io/cs3300-Group22-project2/release-notes.html)

## Quick start

See the [Install Guide](https://landonrenaud.github.io/cs3300-Group22-project2/install-guide.html) for prerequisites, Firebase and USDA setup, local build and run steps, Google Cloud deployment, and troubleshooting. In brief, configure the required environment variables, then from `project2` run `./mvnw spring-boot:run` (Linux/macOS) or `./mvnw.cmd spring-boot:run` (Windows). The app is available at `http://localhost:8080`.

## Repository layout

- `project2/src/main/java` — Spring Boot API and business logic, organized by authentication, ingredients, meals, food search, meal planning, and shared services.
- `project2/src/main/resources/static` — browser interface and JavaScript.
- `project2/src/test/java` — JUnit tests, including controller, service, factory, API client, and repository tests.
- `docs` — GitHub Pages report, install guide, and release notes.
- `.github/workflows/proj2_CICD.yml` — test workflow and Google App Engine deployment from `main`.

Run the full JUnit suite from `project2` with `./mvnw verify` (or `./mvnw.cmd verify` on Windows).
