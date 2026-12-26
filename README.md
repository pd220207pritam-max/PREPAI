# PrepAI — AI-Powered Technical Interview Preparation Platform

PrepAI is a JavaFX 21 desktop application built for students and job seekers preparing for technical interviews and placement assessments. It combines an offline SQLite-backed question bank across 8 core computer science and aptitude subjects with Groq-powered AI quiz generation, skill-based weakness diagnostics, and detailed progress analytics.

---

## Key Features

- **Authentication & Local Profiles**: Sign up and sign in with PBKDF2 password hashing (`600,000` iterations), validation rules, and isolated per-user quiz history and preferences.
- **Practice Setup (Question Bank)**: Configure quizzes across 8 subjects (`Java`, `OOP`, `DSA`, `Algorithms`, `DBMS`, `Operating Systems`, `Computer Networks`, `Aptitude`), choose difficulty (`EASY`, `MEDIUM`, `HARD`), and select 5–30 questions.
- **AI Quiz Generator (Groq API)**: Select a subject, pick curated topics from `SubjectTopicCatalog`, choose difficulty and question count (5–20), and generate tailored multiple-choice questions via Groq (`openai/gpt-oss-120b` by default) that are persisted to your local database.
- **Timed Quiz Engine**: Countdown timer (`75` seconds per question by default), question navigation grid, answer persistence across navigation, double-submit protection (`SubmitGuard`), confirmation dialog, and automatic submission when time expires.
- **Results & Weakness Insights**: Post-quiz score summary, historical average comparison, per-question status grid, breakdown by skill type (`Calculation`, `Conceptual`, `Code Output`, `Problem Solving`) and topic, plus actionable local and AI study advice (`WeaknessAdviceService`).
- **Answer Review & Past Attempts**: Filterable answer audit (`All`, `Incorrect`, `Correct`) with conceptual explanations, alongside a paginated, sortable, and filterable attempt history table.
- **Progress Analytics**: Overall KPIs, interactive score history chart (`Last 10`, `Last 30`, `All`), subject accuracy rankings, and targeted AI practice recommendations.
- **Themes & Settings**: Persistent Light/Dark theme switching, in-app Groq API key & model configuration, and local database details.

---

## Technology Stack

- **Language & Runtime**: Java 21
- **Desktop UI**: JavaFX `21.0.13` (`javafx-controls`, `javafx-fxml`, `javafx-graphics`)
- **Database**: Embedded SQLite via `org.xerial:sqlite-jdbc` (`3.54.1.0`)
- **JSON Processing**: Google Gson (`2.12.1`)
- **AI Integration**: Groq Chat Completions API (`java.net.http.HttpClient`)
- **Build Tool**: Apache Maven (`pom.xml` + Maven Wrapper `mvnw` / `mvnw.cmd`)

---

## Getting Started

### Prerequisites

- **JDK 21** or newer
- **Apache Maven** (or use the included `mvnw` / `mvnw.cmd` wrapper)
- *(Optional)* A **Groq API key** for AI Quiz generation and AI study coaching

### 1. Clone the Repository

```bash
git clone https://github.com/pd220207pritam-max/PREPAI.git
cd PREPAI
```

### 2. Configure Groq AI *(Optional)*

PrepAI works out of the box with its built-in SQLite question bank. To enable AI Quiz generation and AI study coaching, configure your Groq API key using any of these methods (checked in priority order):

1. **Environment variable**:
   ```bash
   export GROQ_API_KEY="your_groq_api_key"
   ```
2. **Project config file** (copy the template — `config/groq.properties` is gitignored):
   ```bash
   cp config/groq.properties.example config/groq.properties
   ```
   Then edit `config/groq.properties`:
   ```properties
   groq.api.key=YOUR_GROQ_API_KEY_HERE
   groq.model=openai/gpt-oss-120b
   groq.timeout.seconds=45
   ```
3. **In-app Settings**: Open **Settings → AI & API** inside PrepAI to save your key and model directly (stored in `~/.prepai/groq.properties` or `config/groq.properties`).

### 3. Build & Run

Using Maven:

```bash
mvn clean compile javafx:run
```

Or using the Maven Wrapper:

- **macOS / Linux**:
  ```bash
  chmod +x mvnw
  ./mvnw javafx:run
  ```
- **Windows**:
  ```powershell
  .\mvnw.cmd javafx:run
  ```

### Optional Launch Flags

You can pass runtime flags when launching `PrepAIApp`:

- `--seconds-per-question=<1..75>`: Override the default 75 seconds per question timer.
- `--db=<path>`: Use a custom SQLite database file path instead of the default `~/.prepai/prepai.db`.

---

## Packaging (Windows)

A PowerShell packaging script is included at `tools/package.ps1` to build a standalone Windows app-image using `jpackage`:

```powershell
.\tools\package.ps1
```

This outputs the packaged application to `dist\PrepAI\PrepAI.exe`.

---

## Project Structure

```text
├── config/
│   └── groq.properties.example        # Sample Groq API configuration
├── src/main/
│   ├── java/com/prepai/
│   │   ├── PrepAIApp.java             # JavaFX application entry point
│   │   ├── ai/                        # GroqClient, AiPromptBuilder, AiQuestionParser
│   │   ├── component/                 # Custom UI components (ModalOverlay, QuestionTextView)
│   │   ├── config/                    # AppConfig, AppContext, GroqConfig, LaunchOptions, SubjectTopicCatalog
│   │   ├── controller/                # FXML controllers (auth, dashboard, practice, mock/AI quiz, quiz, review, attempts, analytics, settings, shell)
│   │   ├── dao/                       # DAO interfaces and SQLite implementations
│   │   ├── database/                  # DatabaseManager & schema initialization/migrations
│   │   ├── exception/                 # Custom application exceptions
│   │   ├── model/                     # Domain models & performance DTOs
│   │   ├── service/                   # Business logic (Auth, Quiz, AiQuiz, Analytics, WeaknessAdvice, Timer, Session, Settings)
│   │   └── util/                      # Helpers (ThemeManager, ScreenNavigator, QuestionClassifier, PasswordHasher, Validators)
│   └── resources/
│       ├── css/                       # Light & dark themes and component styles
│       ├── db/                        # schema.sql and seed SQL files (categories + 8 subjects)
│       ├── fonts/                     # Geist, JetBrains Mono, and Newsreader fonts
│       ├── fxml/                      # JavaFX FXML screen layouts
│       └── icons/                     # Application icons
├── tools/
│   └── package.ps1                    # Windows jpackage bundling script
├── mvnw / mvnw.cmd                    # Maven Wrapper scripts
└── pom.xml                            # Maven project configuration
```

---

## Local Data Storage

All user accounts, preferences, quiz attempts, and AI-generated questions are stored locally in an embedded SQLite database at `~/.prepai/prepai.db` (by default). Sensitive configuration files such as `config/groq.properties`, `.env`, and `*.db` files are excluded via `.gitignore`.
