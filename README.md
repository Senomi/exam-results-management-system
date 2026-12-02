# University SIS – Examination Results & Publication Management Module (Member 03)

A complete, full-stack **Examination Results & Publication Management System** built as a core module of a University Student Information System (SIS). It automates Excel mark sheet ingestion, multi-layer validation, automatic grade calculation, administrative approval workflows, scheduled result publication, and role-based student result access.

---

## Architecture & Tech Stack

### Backend (`/server`)
* **Framework:** Java 17, Spring Boot 3.2.5
* **Security:** Spring Security + Stateless JWT Authentication (Role-Based Access Control: `LECTURER`, `ADMIN`, `STUDENT`)
* **Persistence:** Spring Data JPA, Hibernate, MySQL 8 (with pre-configured H2 in-memory profile for instant zero-config startup)
* **Excel Processing:** Apache POI (`poi-ooxml`) supporting `.xlsx` and `.xls`
* **Scheduling:** Spring `@Scheduled` background worker for automated release of `SCHEDULED` examination results
* **API Documentation:** SpringDoc OpenAPI / Swagger UI (`/swagger-ui.html`)

### Frontend (`/client`)
* **Framework:** React 18 + Vite
* **Styling:** Modern responsive CSS with clean academic dashboard UI
* **Routing & HTTP:** React Router DOM v6 + Axios with JWT interceptor
* **Features:**
  * **Lecturer Portal:** Download sample Excel template, upload `.xlsx`/`.xls` files, inspect row-by-row validation error reports, review calculated grades, submit batches (`DRAFT` -> `PENDING`), and track submission history & rejection reasons.
  * **Administrator Portal:** Review `PENDING` submissions, inspect individual student marks/grades, approve or reject with mandatory rejection feedback, and publish results immediately or schedule a future release timestamp.
  * **Student Portal:** Filter published results by Academic Year and Semester, view GPA/grade summary, and inspect published marks/grades (strictly isolated to `PUBLISHED` records belonging to the authenticated student).

---

## Workflow & State Machine

```text
[Lecturer Uploads Excel]
         │
         ▼
   (Validation & Grade Calc) ──► Invalid Rows? ──► Download/View Row-Level Error Report
         │
         ▼ (Valid Batch Saved)
      [DRAFT]
         │ (Lecturer Submits)
         ▼
     [PENDING] ────────────────► (Admin Rejects + Reason) ──► [REJECTED] (Lecturer fixes & re-uploads)
         │
         ▼ (Admin Approves)
     [APPROVED]
      ├──► (Immediate Publish) ─────────────────────────────► [PUBLISHED] ──► Visible to Students
      └──► (Schedule Date/Time) ──► [SCHEDULED] ──► (Cron Trigger) ──► [PUBLISHED]
```

---

## Quick Start Guide

### 1. Start the Backend Server (`/server`)
By default, the server uses an in-memory **H2 database** pre-seeded with realistic university data (lecturers, admins, students, courses, and enrollments) so you can run and test immediately. To switch to **MySQL**, update `spring.profiles.active=mysql` in `server/src/main/resources/application.properties`.

```bash
cd server
```
On Windows, run `.\mvnw.cmd spring-boot:run` from the `server` directory. The wrapper downloads Maven on first use, so a separate Maven installation is not required.
* **API Base URL:** `http://localhost:8080/api`
* **Swagger UI Docs:** `http://localhost:8080/swagger-ui.html`
* **H2 Console:** `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:sis_exam_db`, User: `sa`, Password: *(blank)*)

### 2. Start the Frontend Client (`/client`)
```bash
cd client
npm install
npm run dev
```
* **Frontend URL:** `http://localhost:5173`

---

## Demo Credentials (Pre-Seeded)

| Role | Username | Password | Assigned Scope |
| :--- | :--- | :--- | :--- |
| **Lecturer** | `lec.perera` | `password123` | Assigned to `CS301` (Software Engineering) & `CS305` (Database Systems) |
| **Lecturer** | `lec.silva` | `password123` | Assigned to `CS310` (Artificial Intelligence) |
| **Administrator** | `admin.exam` | `password123` | Full review, approval, rejection, and publication scheduling access |
| **Student** | `stu.2022001` | `password123` | Reg No: `SC/2022/001` (Enrolled in `CS301`, `CS305`, `CS310`) |
| **Student** | `stu.2022002` | `password123` | Reg No: `SC/2022/002` (Enrolled in `CS301`, `CS305`) |
| **Student** | `stu.2022003` | `password123` | Reg No: `SC/2022/003` (Enrolled in `CS301`, `CS310`) |

---

## Sample Excel Format & Testing
A ready-to-use sample Excel file is included in `/sample-data/CS301_2025_2026_Sem1_Results.xlsx` (along with an intentional error test file `CS301_Invalid_Test.xlsx`). You can also download a fresh template directly from the Lecturer Dashboard.

### Expected Excel Columns:
1. `Student Registration Number` (e.g., `SC/2022/001`)
2. `Course Code` (e.g., `CS301`)
3. `Examination Type` (e.g., `FINAL`, `MIDTERM`, `PRACTICAL`)
4. `Academic Year` (e.g., `2025/2026`)
5. `Semester` (e.g., `1` or `2`)
6. `Marks Obtained` (Numeric `0` – `100`)
7. `Examination Date` (`YYYY-MM-DD`, e.g., `2026-11-15`)

---

## Grading Scale Implemented
| Marks Range | Grade | Grade Point |
| :--- | :--- | :--- |
| 85 – 100 | A+ | 4.0 |
| 70 – 84 | A | 4.0 |
| 65 – 69 | A- | 3.7 |
| 60 – 64 | B+ | 3.3 |
| 55 – 59 | B | 3.0 |
| 50 – 54 | B- | 2.7 |
| 45 – 49 | C+ | 2.3 |
| 40 – 44 | C | 2.0 |
| 35 – 39 | D | 1.0 |
| 0 – 34 | E | 0.0 |
