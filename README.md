# Medical Transcription Service System

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Java Swing](https://img.shields.io/badge/GUI-Java%20Swing-blue)
![MySQL](https://img.shields.io/badge/Database-MySQL%208.0-4479A1?logo=mysql&logoColor=white)
![JDBC](https://img.shields.io/badge/Connectivity-JDBC%208.4.0-green)
![Data Structure](https://img.shields.io/badge/Data%20Structure-FIFO%20Queue-purple)

---

## 1. Project Title

**Medical Transcription Service System (Java Swing + JDBC + MySQL)**

---

## 2. Project Overview

The **Medical Transcription Service System** is a human-assisted clinical documentation and workflow management desktop application built with **Java 21**, **Java Swing**, **JDBC**, and **MySQL**.

In this system, physicians record medical dictations and register audio file metadata (file paths, durations, dates, and notes) in the database. Submitted audio files are placed into a **First-In-First-Out (FIFO) Queue** (`QueueManager` backed by `java.util.LinkedList`) and persisted in MySQL. Available **human transcriptionists** dequeue pending requests in FIFO order, listen to the dictation files, manually transcribe the clinical findings, and store finalized **Medical Reports** in MySQL.

> **Note:** This is a human-assisted transcription workflow management system—not an automated speech-to-text or AI transcription tool.

---

## 3. Problem Statement

Hospitals and clinics generate large volumes of doctor dictation recordings that must be transcribed accurately into formal patient medical reports by trained human transcriptionists. Without structured queuing and tracking:
- Dictation files can be processed out of order, causing older urgent recordings to be delayed.
- Administrators lack visibility into which transcriptionists are `AVAILABLE`, `BUSY`, or `ON_LEAVE`.
- Completed reports, audio metadata, and physician records become fragmented across spreadsheets or folders.

---

## 4. Project Objectives

- Build a clean, layered desktop application demonstrating **Object-Oriented Programming (OOP)** principles and **Data Structures** in an academic and practical setting.
- Implement a genuine **FIFO Queue** (`Queue<TranscriptionRequest>`) synchronized with a relational **MySQL** database via **JDBC**.
- Provide full CRUD, search, assignment, queuing, and reporting modules through a modern **Java Swing GUI** while preserving a **console interface**.
- Maintain strict data integrity using foreign keys, parameterized `PreparedStatement` queries, transactions, and custom exception handling.

---

## 5. Key Features

- **Doctor Management:** Add, view, search (by ID or keyword), update, and delete physician records with duplicate email/license checks.
- **Audio File Management:** Register audio metadata (filename, file path via `JFileChooser`, duration, date, notes), search by ID or keyword, update status, and send eligible `SUBMITTED` files directly to the FIFO queue.
- **Transcriptionist Management:** Manage human transcriptionists, track availability (`AVAILABLE`, `BUSY`, `ON_LEAVE`), update details, and assign pending requests.
- **FIFO Queue Management:** Enqueue requests, peek at the oldest pending request, dequeue and process requests in strict FIFO order, check empty status, and inspect complete MySQL request history.
- **Medical Report Management:** Create reports linked to transcription requests or audio files, view formatted clinical reports, search by ID or keyword, update diagnosis/content, and delete reports.
- **Real-Time Hospital Dashboard:** Live MySQL summary cards (`Doctors`, `Transcriptionists`, `Audio Files`, `Pending Queue`, `Completed Transcriptions`, `Medical Reports`) plus live FIFO Queue Peek and recent reports preview.
- **Dual Entry Points:** Modern desktop Swing GUI (`main.GuiMain`) and preserved console application (`main.Main`).

---

## 6. Application Workflow

```mermaid
flowchart TD
    subgraph intake["Intake and Registration"]
        direction TB
        A["1. Doctor Registration"] --> B["2. Audio Recording Registration (SUBMITTED)"]
        B --> C["3. Audio File Submission (Send to Queue)"]
    end

    subgraph queuing["Queuing and Persistence"]
        direction TB
        D["4. Transcription Request Creation in MySQL (PENDING)"] --> E["5. FIFO Queue Management (LinkedList)"]
    end

    subgraph transcription["Human Transcription"]
        direction TB
        F["6. Transcriptionist Assignment (IN_PROGRESS)"] --> G["7. Manual Audio Transcription"]
    end

    subgraph completion["Completion and Reporting"]
        direction TB
        H["8. Medical Report Creation"] --> I["9. Report Storage and Completion (COMPLETED)"]
    end

    C --> D
    E --> F
    G --> H

    classDef stageBlue fill:#EFF6FF,stroke:#1D4ED8,stroke-width:1.5px,color:#0F172A
    classDef stageTeal fill:#ECFEFF,stroke:#0284C7,stroke-width:1.5px,color:#0F172A
    classDef stageAmber fill:#FFFBEB,stroke:#D97706,stroke-width:1.5px,color:#0F172A
    classDef stageGreen fill:#ECFDF5,stroke:#15803D,stroke-width:1.5px,color:#0F172A

    class A,B,C stageBlue
    class D,E stageTeal
    class F,G stageAmber
    class H,I stageGreen

    style intake fill:#F8FAFC,stroke:#CBD5E1,stroke-width:1px,color:#334155
    style queuing fill:#F8FAFC,stroke:#CBD5E1,stroke-width:1px,color:#334155
    style transcription fill:#F8FAFC,stroke:#CBD5E1,stroke-width:1px,color:#334155
    style completion fill:#F8FAFC,stroke:#CBD5E1,stroke-width:1px,color:#334155
```

---

## 7. Technology Stack

| Layer | Technology |
|---|---|
| Language | Java 21 (JDK 21) |
| Desktop UI | Java Swing (`Nimbus` Look & Feel, `SwingWorker`, `CardLayout`, `JTable`) |
| Database | MySQL Server 8.0 |
| Database Connectivity | JDBC (`mysql-connector-j-8.4.0.jar`) |
| Primary Data Structure | `java.util.Queue<TranscriptionRequest>` (`java.util.LinkedList`) |
| Architecture | Layered MVC-style (`ui` -> `service` -> `dao` -> `database` / `model` / `datastructures`) |

---

## 8. System Architecture

```mermaid
flowchart TD
    subgraph presentation["Presentation Layer"]
        direction TB
        UI["Swing GUI (ui.LoginFrame, ui.MainFrame, ui.panels)"]
        CLI["Console Interface (main.Main)"]
    end

    subgraph business["Application and Data Structures"]
        direction TB
        SVC["Service Layer (service.*)"]
        QM["FIFO Queue Manager (datastructures.QueueManager)"]
        MOD["Domain Models (model.*)"]
    end

    subgraph persistence["Persistence Layer"]
        direction TB
        DAO["DAO Layer (dao.* - PreparedStatement)"]
        CONN["JDBC Connection (database.DatabaseConnection)"]
        DB[("MySQL 8.0 (medical_transcription_db)")]
    end

    UI --> SVC
    CLI --> SVC
    SVC --> QM
    SVC --> DAO
    MOD -.-> SVC
    MOD -.-> DAO
    DAO --> CONN
    CONN --> DB

    classDef layerBlue fill:#EFF6FF,stroke:#1D4ED8,stroke-width:1.5px,color:#0F172A
    classDef layerTeal fill:#ECFEFF,stroke:#0284C7,stroke-width:1.5px,color:#0F172A
    classDef layerSlate fill:#F1F5F9,stroke:#475569,stroke-width:1.5px,color:#0F172A
    classDef layerGreen fill:#ECFDF5,stroke:#15803D,stroke-width:1.5px,color:#0F172A

    class UI,CLI layerBlue
    class SVC,QM layerTeal
    class MOD,DAO,CONN layerSlate
    class DB layerGreen

    style presentation fill:#F8FAFC,stroke:#CBD5E1,stroke-width:1px,color:#334155
    style business fill:#F8FAFC,stroke:#CBD5E1,stroke-width:1px,color:#334155
    style persistence fill:#F8FAFC,stroke:#CBD5E1,stroke-width:1px,color:#334155
```

---

## 9. Project Folder Structure

```text
MedicalTranscriptionSystem/
|-- .vscode/
|   |-- settings.json                    # VS Code Java source, output & library config
|-- database/
|   |-- schema.sql                       # Creates medical_transcription_db & 5 relational tables
|   |-- sample_data.sql                  # Optional SQL starter records
|-- lib/
|   |-- mysql-connector-j-8.4.0.jar      # MySQL Connector/J JDBC driver
|-- src/
|   |-- dao/
|   |   |-- AudioFileDAO.java
|   |   |-- DashboardDAO.java
|   |   |-- DoctorDAO.java
|   |   |-- MedicalReportDAO.java
|   |   |-- TranscriptionRequestDAO.java
|   |   |-- TranscriptionistDAO.java
|   |-- database/
|   |   |-- DatabaseConnection.java      # JDBC connection manager
|   |   |-- SampleDataSeeder.java        # Idempotent JDBC sample data seeder
|   |-- datastructures/
|   |   |-- QueueManager.java            # FIFO Queue implementation using LinkedList
|   |-- exception/
|   |   |-- DatabaseOperationException.java
|   |   |-- DuplicateRecordException.java
|   |   |-- EmptyQueueException.java
|   |   |-- ResourceNotFoundException.java
|   |   |-- ValidationException.java
|   |-- main/
|   |   |-- GuiMain.java                 # Swing GUI entry point
|   |   |-- Main.java                    # Console application entry point
|   |-- model/
|   |   |-- AudioFile.java
|   |   |-- DashboardStats.java
|   |   |-- Doctor.java
|   |   |-- MedicalReport.java
|   |   |-- TranscriptionRequest.java
|   |   |-- Transcriptionist.java
|   |   |-- User.java                    # Abstract base class
|   |-- service/
|   |   |-- AudioFileService.java
|   |   |-- DashboardService.java
|   |   |-- DoctorService.java
|   |   |-- MedicalReportService.java
|   |   |-- TranscriptionQueueService.java
|   |   |-- TranscriptionistService.java
|   |-- test/
|   |   |-- SystemTestRunner.java        # Automated OOP, Queue, JDBC & Swing tests
|   |-- ui/
|       |-- LoginFrame.java              # Hospital login window
|       |-- MainFrame.java               # Sidebar navigation & CardLayout container
|       |-- ServiceContext.java          # Shared service registry across GUI panels
|       |-- panels/
|       |   |-- AudioFilePanel.java
|       |   |-- DashboardPanel.java
|       |   |-- DoctorPanel.java
|       |   |-- MedicalReportDialog.java
|       |   |-- MedicalReportPanel.java
|       |   |-- QueuePanel.java
|       |   |-- RefreshablePanel.java
|       |   |-- TranscriptionistPanel.java
|       |-- theme/
|           |-- UITheme.java             # Blue & white hospital theme helpers
|-- .gitignore
|-- config.properties.example            # Safe database configuration template
|-- README.md
```

---

## 10. Database Design

- **Database Name:** `medical_transcription_db` (`utf8mb4` / `utf8mb4_unicode_ci`)
- **Security & Integrity:**
  - All JDBC queries use `PreparedStatement` to prevent SQL injection and `try-with-resources` for safe resource closure.
  - Enqueue operations execute inside an atomic JDBC transaction (`setAutoCommit(false)` -> `INSERT` request -> `UPDATE` audio status -> `commit()` / `rollback()`).
  - Audio files store file paths and metadata in MySQL rather than binary audio blobs.

---

## 11. Database Tables

| Table | Primary Key | Foreign Keys | Key Constraints & Purpose |
|---|---|---|---|
| `doctors` | `doctor_id` | — | Stores physician profiles; `UNIQUE(email)`, `UNIQUE(license_number)`. |
| `transcriptionists` | `transcriptionist_id` | — | Stores human transcriptionists; `UNIQUE(email)`, `UNIQUE(employee_code)`, `availability_status` (`AVAILABLE`, `BUSY`, `ON_LEAVE`). |
| `audio_files` | `audio_id` | `doctor_id` -> `doctors` | Stores dictation metadata, path, duration, date, and `status` (`SUBMITTED`, `QUEUED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`). |
| `transcription_requests` | `request_id` | `audio_id` -> `audio_files`, `doctor_id` -> `doctors`, `transcriptionist_id` -> `transcriptionists` | Persists FIFO queue requests (`PENDING`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`) with `priority` and timestamps. |
| `medical_reports` | `report_id` | `request_id` -> `transcription_requests` (`UNIQUE`), `audio_id` -> `audio_files`, `doctor_id` -> `doctors`, `transcriptionist_id` -> `transcriptionists` | Stores patient info, diagnosis summary, transcription text, and report date. |

---

## 12. OOP Concepts Used

| Concept | Actual Implementation |
|---|---|
| **Classes & Objects** | Models (`Doctor`, `Transcriptionist`, `AudioFile`, `TranscriptionRequest`, `MedicalReport`), `QueueManager`, DAOs, Services, and Swing panels. |
| **Encapsulation** | Private fields with getters/setters across all models; `QueueManager` encapsulates `private final Queue<TranscriptionRequest> requestQueue`. |
| **Abstraction** | `abstract class User` declares abstract `getRole()` and `displayDetails()`; `RefreshablePanel` abstracts async panel refreshing. |
| **Inheritance** | `Doctor extends User` and `Transcriptionist extends User`, inheriting `id`, `name`, `email`, `phone`, and `getContactSummary()`. |
| **Polymorphism** | `Main.printUserProfile(User user)` dispatches `displayDetails()` dynamically at runtime on `Doctor` and `Transcriptionist` instances. |
| **Constructors** | Overloaded default, pre-insert (no ID), and DB-hydrated (with ID) constructors with `super(...)` chaining. |
| **Method Overloading** | `AudioFileService.searchAudioFiles(int)` vs `searchAudioFiles(String)`; `QueueManager.enqueue(TranscriptionRequest)` vs `enqueue(int, int, int, String, String)`. |
| **Method Overriding** | `@Override` on `getRole()`, `displayDetails()`, and `toString()` in `Doctor` and `Transcriptionist`. |
| **Exception Handling** | Custom exceptions (`ValidationException`, `DuplicateRecordException`, `ResourceNotFoundException`, `EmptyQueueException`, `DatabaseOperationException`) plus Swing error dialogs. |

---

## 13. Data Structures and Algorithms

The core data structure is a **FIFO Queue** implemented in `src/datastructures/QueueManager.java` using `java.util.Queue<TranscriptionRequest>` backed by `java.util.LinkedList<>`:

- **Enqueue (`offer`):** Inserts a new `TranscriptionRequest` at the rear of the queue (`O(1)`).
- **Dequeue (`poll`):** Removes and returns the oldest pending request from the front of the queue (`O(1)`), throwing `EmptyQueueException` if empty.
- **Peek (`peek`):** Inspects the front element without removing it (`O(1)`), throwing `EmptyQueueException` if empty.
- **Traversal & Display:** Iterates front-to-rear (`O(n)`) to list pending requests in FIFO order in both the Swing `QueuePanel` and console UI.
- **Database Synchronization:** On startup and refresh, `TranscriptionQueueService.syncQueueFromDatabase()` loads `PENDING` rows ordered by `requested_at ASC, request_id ASC` so the in-memory FIFO queue and MySQL remain consistent.

---

## 14. GUI Modules

| Module | Class | Capabilities |
|---|---|---|
| **Login Screen** | `ui.LoginFrame` | Split-panel hospital sign-in screen; tests MySQL connectivity and syncs FIFO queue via `SwingWorker`. |
| **Main Frame** | `ui.MainFrame` | Dark-navy left sidebar navigation, `CardLayout` module switching, top header with live FIFO queue badge. |
| **Dashboard** | `ui.panels.DashboardPanel` | 6 MySQL summary cards, live FIFO Queue Peek banner, quick actions, pending queue & recent reports tables. |
| **Doctor Management** | `ui.panels.DoctorPanel` | `JTable` listing, ID/keyword search, scrollable Add/Edit form (including `Department *`), confirmed delete. |
| **Audio Files** | `ui.panels.AudioFilePanel` | `JTable` listing, overloaded search, registration form with `JFileChooser`, status updater, and **Send to Queue**. |
| **Transcriptionists** | `ui.panels.TranscriptionistPanel` | `JTable` with color-coded availability badges, Add/Edit/Delete form, and Assign Pending Request dialog. |
| **Queue Management** | `ui.panels.QueuePanel` | Live FIFO head banner, Enqueue, Peek, Dequeue & Process Oldest, Check Empty, Pending vs All/Completed tabs. |
| **Medical Reports** | `ui.panels.MedicalReportPanel` & `MedicalReportDialog` | `JTable` listing, ID/keyword search, clinical report preview pane, Create/Edit/Delete modal dialogs. |

---

## 15. Prerequisites

- **Java JDK 21** (or JDK 17+)
- **MySQL Server 8.0** (running locally on port `3306`)
- **MySQL Workbench 8.0** (optional, for inspecting tables visually)
- **MySQL Connector/J 8.4.0** (already included at `lib/mysql-connector-j-8.4.0.jar`)

---

## 16. Installation and Setup

1. Clone the repository:
   ```powershell
   git clone https://github.com/Prav-een11/MedicalTranscriptionSystem.git
   cd MedicalTranscriptionSystem
   ```
2. Create your local configuration file from the template:
   ```powershell
   Copy-Item config.properties.example config.properties
   ```
3. Compile all Java source files into `bin/`:
   ```powershell
   New-Item -ItemType Directory -Path bin -Force | Out-Null
   $sources = Get-ChildItem src -Filter *.java -Recurse | ForEach-Object { $_.FullName }
   javac -cp "lib\mysql-connector-j-8.4.0.jar" -d bin $sources
   ```

---

## 17. MySQL Configuration

1. Ensure the **MySQL80** service is running on `localhost:3306`.
2. Execute `database/schema.sql` using MySQL CLI or MySQL Workbench to create `medical_transcription_db` and its 5 tables:
   ```powershell
   Get-Content database\schema.sql -Raw | mysql -h localhost -P 3306 -u root -p
   ```
3. *(Optional)* Populate realistic sample data using either the SQL script or the idempotent Java JDBC seeder:
   ```powershell
   java -cp "bin;lib\mysql-connector-j-8.4.0.jar" database.SampleDataSeeder
   ```

---

## 18. JDBC Configuration

Edit your local `config.properties` file (excluded from Git via `.gitignore`):

```properties
db.url=jdbc:mysql://localhost:3306/medical_transcription_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.username=root
db.password=YOUR_MYSQL_PASSWORD
```

`DatabaseConnection` resolves credentials in the following order:
1. Runtime override via `DatabaseConnection.configure(...)`
2. Environment variables: `MTS_DB_URL`, `MTS_DB_USER`, `MTS_DB_PASSWORD`
3. Local `config.properties`

The MySQL JDBC driver JAR is bundled at `lib/mysql-connector-j-8.4.0.jar` and referenced in `.vscode/settings.json`.

---

## 19. How to Run the Application

### Launch the Swing Desktop GUI (Recommended)
```powershell
java -cp "bin;lib\mysql-connector-j-8.4.0.jar" main.GuiMain
```

### Launch the Preserved Console Application
```powershell
java -cp "bin;lib\mysql-connector-j-8.4.0.jar" main.Main
```

> **IDE Tip:** Open the `MedicalTranscriptionSystem` folder in VS Code with the **Extension Pack for Java** installed and run `src/main/GuiMain.java` or `src/main/Main.java`.

---

## 20. Login Information

The Swing portal login screen (`ui.LoginFrame`) includes built-in demo operator credentials for academic evaluation:

- **Username:** `admin`
- **Password:** `admin123`

> **Security Note:** MySQL database credentials are never stored in source code or committed to GitHub; they live strictly in your local `config.properties` file or environment variables.

---

## 21. Testing

Run the included verification suite (`test.SystemTestRunner`):

- **In-memory OOP & Queue tests only (no database required):**
  ```powershell
  java -cp "bin;lib\mysql-connector-j-8.4.0.jar" test.SystemTestRunner --queue-only
  ```
- **Full MySQL, JDBC, FIFO Queue & Swing GUI integration tests:**
  ```powershell
  java -cp "bin;lib\mysql-connector-j-8.4.0.jar" test.SystemTestRunner
  ```

---

## 22. Limitations

- Audio files are tracked by file path and metadata only; there is no built-in audio waveform player inside the Swing UI.
- Portal operator login uses demo credentials in `LoginFrame` rather than a separate database `users` table with salted password hashes.
- Designed as a single-station desktop application rather than a multi-user networked web service.

---

## 23. Future Enhancements

- Embedded Java audio playback controls in `AudioFilePanel` for transcriptionists while typing reports.
- Database-backed authentication with hashed passwords and role-based access (`Admin`, `Doctor`, `Transcriptionist`).
- Export finalized `MedicalReport` records to PDF or printable clinical formats.
- Audit log history for status transitions and report edits.

---

## 24. Author

- **Name:** PRAVEEN P
- **Register Number:** 2117250020308
- **Subject:** Object-Oriented Programming and Data Structures
- **GitHub:** [https://github.com/Prav-een11/MedicalTranscriptionSystem](https://github.com/Prav-een11/MedicalTranscriptionSystem)
