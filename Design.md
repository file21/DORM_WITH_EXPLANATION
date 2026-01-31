# Design.md — Dormitory Management System (CSV + JavaFX)

This document explains the **system design** of the repo for a reader who:
- already understands core OOP (encapsulation, inheritance, polymorphism), and
- is new-ish to **JavaFX desktop apps** and the **DAO + service** layering patterns.

---

## 1) What the app is

A **JavaFX desktop application** that manages:
- **student registration**
- **two-phase dorm application workflow**
- **admin review + status updates**
- **building assignment**
- **announcements**
- **staff ↔ student messaging**
- **owner-managed staff accounts**

Persistence is **CSV files** under `data/` (created automatically).

---

## 2) Architectural style

This repo uses a simple layered architecture:

- **UI layer (`dorm.ui`)**  
  JavaFX screens. They build nodes, capture events, and call the service.

- **Service layer (`dorm.service`)**  
  `DatabaseDormService` = *use-cases / business rules*.  
  It coordinates multiple repositories in the correct order.

- **DAO layer (`dorm.dao`)**  
  Repository interfaces + CSV implementations.  
  They translate domain objects ⇄ CSV rows.

- **Domain model (`dorm.model`)**  
  Plain objects/enums: `Student`, `DormApplication`, `User`, `Announcement`, etc.

- **Utility (`dorm.util`)**  
  `CsvHelper` with shared CSV read/write/escape logic.

### Package / module view (high-level)

```mermaid
flowchart TD
  App[App.java] --> UI[ui/* JavaFX screens]
  App --> Service[DatabaseDormService]
  Service --> DAO[dao/* repositories]
  DAO --> Csv[util/CsvHelper]
  DAO --> Data[data/*.csv]
  Service --> Model[model/* domain objects]
  UI --> Model
```

**Key point:** JavaFX screens **do not** touch CSV files directly.  
They call the service, and the service calls repositories.

---

## 3) Domain model (what data exists)

### Core entities

- `User`  
  Used for staff accounts: `ADMIN`, `OWNER` (and optionally other roles if you add them).

- `Student`  
  Holds login credentials **plus** application-related fields (address, sponsorship, etc.).  
  This design choice avoids splitting student profile across multiple tables/files.

- `DormApplication`  
  Workflow record for a student. Tracks status, notes, and response history.

- `Announcement`  
  Public posts visible to students.

- `Message`  
  Direct messages with read/unread tracking.

### Domain class diagram

```mermaid
classDiagram
  class User {
    -String id
    -String username
    -String password
    -Role role
    -String displayName
  }

  class Student {
    -String id
    -String username
    -String password
    -String displayName
    -String studentId
    -Gender gender
    -College college
    -Residency residency
    -String city
    -String subcity
    -String woreda
    -SponsorshipType sponsorshipType
    -String disabilityInfo
    -String emergencyContactName
    -String emergencyContactPhone
    -String transactionId
    -String assignedBuilding
  }

  class DormApplication {
    -String id
    -Student student
    -ApplicationStatus status
    -String adminNote
    -String submittedDate
    -String responseHistory
  }

  class Announcement {
    -String id
    -String title
    -String body
    -String createdBy
    -LocalDateTime createdAt
  }

  class Message {
    -String id
    -String fromUser
    -String toUser
    -String content
    -LocalDateTime sentAt
    -boolean read
  }

  DormApplication --> Student : "has 1"
```

---

## 4) Persistence design (DAO pattern + CSV)

### Why repositories exist

Repositories provide an abstraction:

- UI and service **do not care** how data is stored.
- Today: CSV.
- Tomorrow: MySQL / SQLite.
- The rest of the app can stay mostly unchanged.

### Repository interfaces (contracts)

- `UserRepository`
- `StudentRepository`
- `ApplicationRepository`
- `AnnouncementRepository`
- `MessageRepository`

Each defines the operations needed by the service layer (find, save, update, delete, etc.).

### CSV implementations

- `CsvUserRepository`
- `CsvStudentRepository`
- `CsvApplicationRepository`
- `CsvAnnouncementRepository`
- `CsvMessageRepository`

They store rows with a fixed column order (see each `HEADER` constant).

**Important constraint:** CSV repositories typically do *read-all → modify in memory → write-all*.  
That is OK for small student projects, but you should keep it in mind if scaling.

### `CsvHelper` responsibilities

- create `data/` folder if missing
- read rows and parse CSV quoting rules
- write rows with correct escaping
- append with header when file doesn’t exist

---

## 5) Service layer (use cases / workflows)

`DatabaseDormService` is the “brain” of the app.

### What belongs here vs. UI

**UI should:**
- collect input from text fields
- do basic “empty field” validation
- show alerts
- call service methods

**Service should:**
- enforce app rules (no duplicates, workflow transitions)
- update multiple repositories consistently
- build new domain objects (IDs, timestamps)
- expose “queries” like: getApplications(), getAnnouncements(), etc.

### Key rules implemented

- **Login**: can return either `User` (staff) or `Student` (student).
- **Username uniqueness**: checks both repositories (users + students).
- **Student ID format**: `UGR/XXXX/YY` validated using string operations (no regex).
- **Two-phase workflow**:
  - Phase 1 submit → status `PHASE_ONE_PENDING`
  - Admin approves → `PHASE_ONE_APPROVED`
  - Phase 2 allowed only when Phase 1 is approved
  - Phase 2 submit → status `PHASE_TWO_PENDING`
  - Admin approves → `PHASE_TWO_APPROVED`
- **Building assignment** sets `assignedBuilding` on the student and status `ASSIGNED`.

---

## 6) UI design (JavaFX screens)

This project uses **no FXML**. Each screen builds JavaFX nodes in Java code.

Screens:
- `LoginViewDb`  
  Tabs: login and student registration.
- `StudentDashboardDb`  
  Tabs: Phase 1, Phase 2, Profile, Announcements, Messages.
- `AdminDashboardDb`  
  Tabs: Applications workflow, search/export, announcements, messaging.
- `OwnerDashboardDb`  
  Same as admin + staff account management.

### Navigation

The UI “navigates” by replacing the current `Scene` root:

- Login success → create dashboard → `stage.setScene(new Scene(dashboard.getRoot(), ...))`

---

## 7) UML sequence diagrams (core flows)

### 7.1 Login

```mermaid
sequenceDiagram
  actor Person
  participant UI as LoginViewDb
  participant S as DatabaseDormService
  participant UR as UserRepository
  participant SR as StudentRepository

  Person->>UI: enter username+password
  UI->>S: authenticate(u,p)
  S->>UR: findByUsername(u)
  alt Staff user found & password match
    UR-->>S: User
    S-->>UI: Optional(User)
    UI-->>Person: open Admin/Owner dashboard
  else Not staff user
    S->>SR: findAll()
    SR-->>S: students list
    S-->>UI: Optional(Student) or empty
    UI-->>Person: open Student dashboard or show error
  end
```

### 7.2 Student submits Phase 1

```mermaid
sequenceDiagram
  actor Student
  participant UI as StudentDashboardDb
  participant S as DatabaseDormService
  participant SR as StudentRepository
  participant AR as ApplicationRepository

  Student->>UI: fill Phase 1 form
  UI->>S: submitPhaseOneApplication(student, ...)
  S->>SR: update(student)
  S->>AR: findByStudent(student)
  alt application already exists
    S->>AR: update(app status=PHASE_ONE_PENDING)
  else new application
    S->>AR: save(new DormApplication)
  end
  S-->>UI: DormApplication
  UI-->>Student: status label updates
```

### 7.3 Admin approves Phase 1 and notifies student

```mermaid
sequenceDiagram
  actor Admin
  participant UI as AdminDashboardDb
  participant S as DatabaseDormService
  participant AR as ApplicationRepository
  participant MR as MessageRepository

  Admin->>UI: select apps + Approve Phase 1
  UI->>S: approvePhaseOne(app, note)
  S->>AR: update(app status=PHASE_ONE_APPROVED + responseHistory)
  UI->>S: sendMessage("admin", studentUsername, "Approved ...")
  S->>MR: save(Message)
```

### 7.4 Assign building

```mermaid
sequenceDiagram
  actor Admin
  participant UI as AdminDashboardDb
  participant S as DatabaseDormService
  participant SR as StudentRepository
  participant AR as ApplicationRepository

  Admin->>UI: assign building name
  UI->>S: assignBuilding(student, buildingName)
  S->>SR: update(student.assignedBuilding)
  S->>AR: findByStudent(student)
  S->>AR: update(app status=ASSIGNED)
```

---

## 8) Dependency wiring (how objects are created)

The app uses manual dependency wiring in `App.start()`:

- create repositories via `DaoFactory`
- pass repositories into `DatabaseDormService`
- pass service into the first UI screen

This is **manual dependency injection**. It is simple and suitable for a course project.

---

## 9) Where to add new features (extension map)

Common additions and where they belong:

- **New validation rule** (e.g., transaction ID format)  
  → add in `DatabaseDormService` and call from UI before submit.

- **New stored attribute** (e.g., “Department”)  
  → add field to `Student`, update CSV header + mapping in `CsvStudentRepository`, update UI forms.

- **Switch to MySQL**
  1) Keep repository interfaces.
  2) Create `MysqlStudentRepository`, `MysqlUserRepository`, etc.
  3) Update `DaoFactory` to return MySQL repos.
  4) Service/UI mostly stays the same.

---

## 10) Suggested commit messages (practical guide)

You can commit in small, reviewable chunks. Example commit comments:

### Documentation
- `docs: add Design.md with UML + flow diagrams`
- `docs: clarify data folder + CSV persistence rules`

### Comments / readability (no behavior change)
- `refactor: add Javadoc to service/dao/ui classes`
- `refactor: comment CSV read/write mapping in repositories`
- `refactor: explain JavaFX event handlers in dashboards`

### Behavior changes
- `feat: enforce unique studentId on registration`
- `feat: prevent phase 2 submission before phase 1 approval`
- `fix: handle missing CSV files gracefully`

### Folder intent commit messages (when adding a new folder/file)
- `chore: add dao/ interfaces for persistence contracts`
- `chore: add service layer for dorm workflows`
- `chore: add ui screens for role-based dashboards`
- `chore: add util CsvHelper for safe CSV I/O`

---

## 11) Quick “reading order” for reviewers

If someone is reading the repo from scratch:

1) `README.md` (features + flow)
2) `App.java` (wiring / entry point)
3) `DatabaseDormService` (all use cases)
4) DAO interfaces (contracts)
5) CSV repositories (persistence mapping)
6) UI screens (how use cases are triggered)
7) Models/enums (data shapes)

