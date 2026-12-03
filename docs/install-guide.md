# Install Guide

This guide covers local setup, configuration, build, run, deployment, and common problems. The GitHub Pages site hosts the project documentation only; the Java application runs locally or on Google App Engine.

## Prerequisites

- A computer with Java JDK 21 and Git installed.
- Internet access for Maven dependencies and Firebase/USDA services.
- A modern browser (Chrome/Firefox).
- A Firebase project with Email/Password Authentication and Realtime Database enabled for live use.
- A USDA FoodData Central API key for food search and nutrition lookup.
- For manual Google Cloud deployment: the Google Cloud CLI (`gcloud`) and an account allowed to deploy to the target project. For the automated deployment path, the repository also needs GitHub Actions Workload Identity Federation configured.

The Maven wrapper is included, so a separate Maven installation is not needed. The app is configured for Java 21 in `project2/pom.xml` and `app.yaml`.

## Download the source

Clone the repository and enter the project directory:

```bash
git clone https://github.com/LandonRenaud/cs3300-Group22-project2.git
cd cs3300-Group22-project2
```

## Firebase setup

1. Create a Firebase project.
2. In **Authentication → Sign-in method**, enable **Email/Password**.
3. Create a **Realtime Database** in locked mode and copy its database URL.
4. Set the database rules to restrict access to each signed-in user's own UID path, then publish the rules:

   ```json
   {
     "rules": {
       ".read": false,
       ".write": false,
       "users": {
         "$uid": {
           ".read": "auth != null && auth.uid === $uid",
           ".write": "auth != null && auth.uid === $uid"
         }
       }
     }
   }
   ```

5. Register a Firebase Web App and copy its Firebase Web API key. The backend uses this key for signup, login, and token refresh; it must be configured server-side.

The app stores user data under `/users/{uid}/ingredients`, `/users/{uid}/meals`, and `/users/{uid}/savedMealPlans`. The backend includes the current Firebase ID token with Realtime Database REST requests.

## USDA FoodData Central setup

Request an API key from [api.data.gov](https://api.data.gov/signup/). The app uses the key on the server for autocomplete/search and nutrition details. Do not put it in frontend files or commit it to the repository.

## Configure and run locally

From the repository root, build the application:

### Linux or macOS

```bash
cd project2
mvn clean package
```

Set the server configuration and start Spring Boot from the `project2` directory:

```bash
export FIREBASE_WEB_API_KEY="your-firebase-web-api-key"
export FIREBASE_DATABASE_URL="https://your-database-name.your-region.firebasedatabase.app"
export FDC_API_KEY="your-data-gov-api-key"
mvn spring-boot:run
```

### Windows PowerShell

```powershell
cd project2
$env:FIREBASE_WEB_API_KEY="your-firebase-web-api-key"
$env:FIREBASE_DATABASE_URL="https://your-database-name.your-region.firebasedatabase.app"
$env:FDC_API_KEY="your-data-gov-api-key"
mvn clean package
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). Create an account with an email address and password, then use the pantry, meals, food search, and planner pages.

The test profile uses in-memory repositories and does not need live Firebase or USDA credentials.

## Configuration reference

| Name | Where configured | Purpose |
|---|---|---|
| `FIREBASE_WEB_API_KEY` | Local environment; GitHub Actions secret for deployment | Firebase email/password signup, login, and token refresh. |
| `FIREBASE_DATABASE_URL` | Local environment; GitHub Actions secret for deployment | Firebase Realtime Database endpoint. |
| `FDC_API_KEY` | Local environment; GitHub Actions secret for deployment | USDA FoodData Central searches and food details. |
| `GCP_PROJECT_ID` | GitHub Actions variable | Google Cloud project for App Engine deployment. |
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | GitHub Actions variable | Workload Identity Federation provider used by GitHub Actions. |
| `GCP_DEPLOY_SERVICE_ACCOUNT` | GitHub Actions variable | Service account used for deployment. |

Do not commit API keys, passwords, service-account keys, or other credentials. GitHub Actions uses Workload Identity Federation; do not create or store a long-lived service-account key for this workflow. Firestore is not used by this application.

## Deploy to Google Cloud

This project can be deployed in either of these ways:

1. **Automated:** GitHub Actions runs tests and deploys to App Engine when a change is pushed to `main`.
2. **Manual:** A developer uses the Google Cloud CLI to deploy from a local checkout. This path does not use GitHub Actions or Workload Identity Federation.

### Automated deployment with GitHub Actions

The repository's `.github/workflows/proj2_CICD.yml` runs JUnit verification and then deploys to Google App Engine on pushes to `main`. Before using it, configure the three GitHub Actions variables and three secrets in the [configuration reference](#configuration-reference), and configure the matching Workload Identity Federation and service-account permissions in Google Cloud.

Push a change to `main` to start the workflow. Check the repository's **Actions** tab for the JUnit and deployment job results. After a successful deployment, use the URL shown in the App Engine deployment output or run `gcloud app browse` with the project selected. Add the verified application URL to the root README and the project links on this site before submission.

### Manual deployment with the Google Cloud CLI

This repository has a root `app.yaml` with the Java 21 App Engine Standard runtime settings. The GitHub Actions workflow copies that file into `project2` before deploying. For a manual deployment, make the same copy locally and add the runtime configuration values there. The app needs `FIREBASE_WEB_API_KEY`, `FIREBASE_DATABASE_URL`, and `FDC_API_KEY` at startup.

#### 1. Install and sign in to the Google Cloud CLI

Install the [Google Cloud CLI](https://cloud.google.com/sdk/docs/install) and update it. Install the App Engine Java component if your CLI installation supports components:

```bash
gcloud components update
gcloud components install app-engine-java
gcloud auth login
```

If you installed `gcloud` through a Linux package manager, install or update the App Engine component with that same package manager. See Google's [App Engine Java development setup](https://cloud.google.com/appengine/docs/standard/setting-up-environment?tab=java) if the component command is unavailable.

#### 2. Prepare the Google Cloud project

In Google Cloud Console, select or create a project and link a billing account. Enable the required APIs, then select the project in `gcloud`:

```bash
gcloud services enable appengine.googleapis.com cloudbuild.googleapis.com artifactregistry.googleapis.com --project=YOUR_PROJECT_ID
gcloud config set project YOUR_PROJECT_ID
gcloud config get-value project
```

Replace `YOUR_PROJECT_ID` with the project's ID (not its display name) and confirm the last command prints it. Check whether App Engine is already initialized:

```bash
gcloud app describe --project=YOUR_PROJECT_ID
```

If no App Engine application exists yet, create one and choose an available region:

```bash
gcloud app create --region=us-central --project=YOUR_PROJECT_ID
```

Each Google Cloud project has one App Engine application, and its region cannot be changed after creation. Pick the region deliberately; if the app already exists, use its existing region and skip this creation step. Google documents project, billing, and App Engine setup in [Setting up your App Engine project](https://cloud.google.com/appengine/docs/standard/managing-projects-apps-billing).

For a least-privilege deployment account, ask the project administrator to grant the roles Google requires for App Engine deployments: `roles/appengine.deployer`, `roles/iam.serviceAccountUser` on the App Engine service account, `roles/cloudbuild.builds.editor`, and `roles/storage.objectAdmin`. Creating the App Engine application also requires project/app-creation permissions, and linking billing requires billing permissions. Cloud Build's own service account may need separate permissions in a new or restricted project. See Google's [App Engine roles guide](https://cloud.google.com/appengine/docs/standard/roles) and [Cloud Build permissions for App Engine](https://cloud.google.com/build/docs/deploying-builds/deploy-appengine). If deployment reports a permission error, ask the project administrator to check the relevant identity and build logs rather than granting broad project access by default.

#### 3. Prepare the local App Engine configuration

From the repository root, copy the checked-in runtime settings into the Maven project directory:

```bash
cp app.yaml project2/app.yaml
```

In Windows PowerShell, use:

```powershell
Copy-Item app.yaml project2\app.yaml
```

Open `project2/app.yaml` and add your Firebase and USDA values under `env_variables`. It should look like this, with your actual values substituted:

```yaml
runtime: java21
env: standard
service: default

env_variables:
  FIREBASE_WEB_API_KEY: "your-firebase-web-api-key"
  FIREBASE_DATABASE_URL: "https://your-database-name.your-region.firebasedatabase.app"
  FDC_API_KEY: "your-data-gov-api-key"
```

These values become part of the deployed App Engine service configuration and are available to project administrators. Keep access to the Google Cloud project limited to trusted people. Do not add the values to the checked-in root `app.yaml`, commit `project2/app.yaml`, or paste credentials into a public issue or chat. After deployment, check `git status` to ensure the local config was not staged. If you created `project2/app.yaml` only for this deployment, remove it from the working tree when finished; the deployed service keeps its configuration.

The `env_variables` format is supported by App Engine's [`app.yaml` configuration](https://cloud.google.com/appengine/docs/standard/reference/app-yaml#env_variables). This project currently reads these values from environment variables, so a manual deploy must provide them in the service configuration.

#### 4. Deploy the application

From the repository root, enter `project2` and deploy its `app.yaml`:

```bash
cd project2
gcloud app deploy app.yaml --project=YOUR_PROJECT_ID
```

Review the project and version when prompted. By default, App Engine routes traffic to the newly deployed version after a successful deployment. The command uploads the project source and uses Cloud Build to build the Java service. See Google's [Java deployment instructions](https://cloud.google.com/appengine/docs/standard/java-gen2/runtime#deploying_a_maven_source_project) for details.

#### 5. Verify the deployment

Use the CLI to open the service or list deployed versions:

```bash
gcloud app browse --project=YOUR_PROJECT_ID
gcloud app versions list --service=default --project=YOUR_PROJECT_ID
```

On the live site, create an account or sign in, add a pantry item, search for a food, and open the planner. This checks that the service started with its Firebase and USDA configuration. Copy the working App Engine URL into the README and project links in `docs/index.md`.

If a new version builds but you do not want it to receive traffic automatically, deploy with `--no-promote`; after testing, route traffic to the intended version through App Engine's **Versions** page in Google Cloud Console. Review Google's [`gcloud app deploy` reference](https://cloud.google.com/sdk/gcloud/reference/app/deploy) for deployment options.

## Troubleshooting

| Symptom | Check |
|---|---|
| `./mvnw` is not recognized on Windows | Use `./mvnw.cmd` in PowerShell, or `mvnw.cmd` from Command Prompt. |
| Maven build cannot resolve dependencies | Check internet access, confirm Java 21 is installed, then rerun the wrapper command. |
| App fails to start due to configuration | Confirm all three local environment variables are set in the same terminal session used to launch Spring Boot. Verify the database URL has no extra spaces or typo. |
| Signup or login fails | Confirm Email/Password Authentication is enabled and `FIREBASE_WEB_API_KEY` is the Web App key for the intended Firebase project. |
| Database requests return unauthorized/permission errors | Confirm `FIREBASE_DATABASE_URL` points to the intended database, the user is signed in, the token is current, and the rules allow the authenticated UID's `/users/{uid}` path. |
| Food search fails or returns no results | Confirm `FDC_API_KEY` is valid, the server has internet access, and the query has been entered. USDA service or quota errors can also interrupt lookups. |
| App Engine deployment fails | Check the preceding JUnit job, GitHub Actions variable and secret names, Workload Identity Federation provider, service-account permissions, App Engine setup, and deployment log in the Actions run. |

## More information

- [Project 2 Report](project2-report.html)
- [Release Notes](release-notes.html)
- [Source repository](https://github.com/LandonRenaud/cs3300-Group22-project2)
