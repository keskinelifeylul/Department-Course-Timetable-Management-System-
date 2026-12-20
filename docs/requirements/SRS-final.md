# Software Requirements Specification (SRS) — Final

## Cover

| Field | Value |
| :--- | :--- |
| **Project** | Department Course Timetable Management System |
| **Document** | Software Requirements Specification (SRS) |
| **Version** | Final |
| **Date** | 20.12.2026 |
| **Team** | Arda Güneş (`ardagunes1907`) · Elif Eylül Keskin (`keskinelifeylul`) |
| **Member 1** | Arda Güneş · `ardagunes1907` |
| **Member 2** | Elif Eylül Keskin · `keskinelifeylul` |
| **Repository** | https://github.com/keskinelifeylul/Department-Course-Timetable-Management-System- |

## Revision History

| Version | Date | Author(s) | Summary of changes |
| :--- | :--- | :--- | :--- |
| **v1** | 30.10.2026 | Arda Güneş, Elif Eylül Keskin | Initial requirements from the project description |
| **v2** | 10.11.2026 | Arda Güneş, Elif Eylül Keskin | Requirements split into single testable sentences (`FR-01`–`FR-26`); input file formats aligned with SDD v2; HC violation messages and assumptions added |
| **Final** | 20.12.2026 | Arda Güneş, Elif Eylül Keskin | Aligned with final delivered Java application (`v4.0.0`): added CSV export alongside TXT in `FR-08`, documented sample-screen inconsistencies in §2.4, documented `data/clean/` and `data/stress/` datasets, verified every requirement against real test runs (`Test-Results.md`) |

---

## 1. Introduction

### 1.1 Purpose
This document defines what the Department Course Timetable Management System must do: load course, instructor, room and special-request data, automatically generate a weekly timetable, detect and manage conflicts, support manual modifications, and generate classroom request email drafts and saved timetable files. It reflects the final delivered application.

### 1.2 Scope

**In Scope**
- Loading course, instructor, room and special-request data from external CSV and TXT files, with validation and warnings for faulty records.
- Splitting every course into a theory block and/or a laboratory block (sessions).
- Automatically generating a weekly timetable (Monday–Friday, `09:00–17:00`) for each of the four year groups.
- Assigning each session to a time slot and a suitable classroom or laboratory while strictly enforcing hard constraints `HC-01`–`HC-09`.
- Considering soft constraints `SC-01`–`SC-04` and displaying warnings when preferences cannot be satisfied.
- Handling special scheduling requests (`FIXED_TIME`, `SPECIFIC_ROOM`, `UNAVAILABLE_DAY`, `LAB_BEFORE_THEORY`) classified as `MANDATORY` or `PREFERRED`.
- Reporting sessions that cannot be assigned, separating room shortages (`NO ROOM`) from other scheduling problems (`CONSTRAINT`).
- Viewing timetables by year group or all scheduled sessions, and manually modifying or removing assignments using the exact same hard-constraint checks as automatic scheduling.
- Suggesting a free time and generating/saving a formal classroom request email draft for `NO ROOM` sessions.
- Saving the generated timetable and reports to `output/timetable.txt` and `output/timetable.csv`.

**Out of Scope**
- Database integration and database management.
- Web-based, mobile or graphical (JavaFX/Swing) user interfaces; the system uses a console menu.
- Sending emails automatically (SMTP/network); only a text draft is displayed and saved to a file.
- Student-level course registration, enrollment and elective-course conflict checking.
- Globally optimal timetables, numerical preference scoring, and advanced optimization algorithms (backtracking, ILP, genetic algorithms).
- Network communication and synchronization with external university systems.
- Multiple user roles, user accounts and authentication.

### 1.3 Definitions

| Term | Definition |
| :--- | :--- |
| **Session (block)** | One theory (`-T`) or laboratory (`-L`) block of a course, scheduled completely in consecutive one-hour slots on a single day and in one room (e.g., `SENG201-T`, `SENG201-L`). |
| **Time slot** | A one-hour period between `09:00` and `17:00`, Monday to Friday (8 slots/day, 40 slots/week). A session occupies as many consecutive slots as its hours. |
| **Year group** | The students of one year of the undergraduate program (Year 1, 2, 3 or 4). Mandatory courses in the same year group are assumed to share students and must not overlap. |
| **Coordinator** | The Department Course Timetable Coordinator, the sole user of the system. |
| **Hard constraint** | A mandatory rule (`HC-01`–`HC-09`) that every assignment must satisfy. Any placement violating a hard constraint is rejected. |
| **Soft constraint** | A preference (`SC-01`–`SC-04`) that the system tries to satisfy first. A violation is accepted with a warning naming the SC code. |
| **Special request** | An extra scheduling rule from `constraints.txt` (`FIXED_TIME`, `SPECIFIC_ROOM`, `UNAVAILABLE_DAY`, `LAB_BEFORE_THEORY`), marked `MANDATORY` (hard) or `PREFERRED` (soft). |
| **Unscheduled session** | A session that could not be placed. Classified as `NO ROOM` (no room of required type and capacity is available; candidate for option 7) or `CONSTRAINT` (blocked by instructor, year group, working hours, or a mandatory request). |
| **Classroom request email** | A formal text draft addressed to the Student Affairs Office requesting an external room for a `NO ROOM` session, displayed on screen and saved to `output/`. |

### 1.4 References
- SENG 271 Software Project Assignment: Department Course Timetable Management System
- SENG 271 Term Project Guide: Requirements, Design and Teamwork
- SENG 271 Week 13 / Checkpoint 3: Final Project Evaluation
- Software Design Document (SDD) Final, `docs/design/SDD-final.md`
- Manual Test Results, `docs/testing/Test-Results.md`

---

## 2. Overall Description

### 2.1 Product Perspective
The Department Course Timetable Management System is a stand-alone Java console application for a four-year Software Engineering department. It reads external input files from `data/` (or a custom directory passed as a command-line argument, such as `data/clean` or `data/stress`), runs a deterministic rule-based scheduling algorithm, allows interactive inspection and manual edits, and writes timetables and email drafts to `output/`.

### 2.2 User

| User | Main goals | Characteristics |
| :--- | :--- | :--- |
| **Department Course Timetable Coordinator** | Load department data, generate weekly timetables, inspect conflicts/warnings, perform validated manual adjustments, draft classroom request emails, and export timetables. | Familiar with department courses, rooms and scheduling rules; does not require programming knowledge to operate the console menu. |

### 2.3 Operating Environment
Written in Java (JDK 17+; compiled and verified on OpenJDK 21.0.12.1) using only the Java standard library. Runs on Windows, Linux and macOS via `javac -encoding UTF-8 -d out src/*.java` and `java -cp out Main`, or via the provided `run.bat` and `run.sh` scripts.

### 2.4 Assumptions, Team Decisions and Sample-Screen Inconsistencies

**Design & Domain Assumptions**
1. **Working hours:** Monday–Friday, `09:00–17:00` in one-hour slots; every session must end by `17:00`.
2. **12:00–13:00 slot:** *Question: Is `12:00–13:00` a normal slot or a lunch break?* **Decision:** Normal slot, because Assignment §3.3 explicitly lists `12:00–13:00` among the eight available daily slots.
3. **Room type for courses with both theory and lab hours:** *Question: How is the required room type represented when a course has both theory and lab hours?* **Decision:** Room type is derived directly from each session block (`THEORY -> CLASSROOM`, `LAB -> LABORATORY`). Therefore `courses.csv` uses 7 columns (`code,title,year,instructorId,theoryHours,labHours,students`), matching the Term Project Guide (p. 5).
4. **Laboratory on the same day as theory (`SC-01`):** *Question: May a lab block take place on the same day as its theory block?* **Decision:** Yes, provided the lab starts at or after the theory block's end hour (`lab.startHour >= theory.endHour`).
5. **Morning / Afternoon definition (`SC-02`):** `"MORNING"` means the session finishes by `13:00` (`endHour <= 13`); `"AFTERNOON"` means the session starts at `13:00` or later (`startHour >= 13`).
6. **Gaps (`SC-03`):** A gap is one or more empty hours strictly between two scheduled sessions of the same year group on the same day.
7. **Unscheduled classification (`ProblemType`):** Only two problem types are used — `NO_ROOM` and `CONSTRAINT` — matching Screen 5 and the Term Project Guide; exact details and HC codes are recorded in the reason string.
8. **Mandatory request conflicts:** A `MANDATORY` `FIXED_TIME` request that violates another hard constraint is never relocated automatically; it is left unscheduled as `CONSTRAINT` with the violated HC code.
9. **Input encoding:** Plain text UTF-8 files (BOM-tolerant); first non-empty, non-comment line of CSV files is a header; `#` starts comment lines in TXT files.

**Inconsistencies Identified in the Assignment's Illustrative Screens (§4)**
The assignment notes that Screens 1–7 are illustrative only. During analysis we found three hard/soft inconsistencies in the printed example outputs that our system **intentionally does NOT copy**:
1. **Dr. Kaya double-booked (`HC-01` violation in Screens 3 & 4):** Screen 3 places both `SENG101-T` (Dr. Kaya, `A101`) and `SENG203-T` (Dr. Kaya, `A102`) on `Monday 09:00–12:00`. Our scheduler enforces `HC-01` and places `SENG203-T` on `Tuesday 09:00–12:00` instead.
2. **Insufficient room capacity (`HC-05` violation in Screen 3):** Screen 3 places `SENG301-T` (**45 students**) in `A102` (capacity **40**). Our scheduler enforces `HC-05` and places `SENG301-T` in `A101` (capacity **80**).
3. **Unnecessary morning-preference violation (`SC-02` in Screen 3):** Screen 3 places `SENG401-T` on `Mon 13:00–15:00` with an `SC-02` warning even though `A102` and Dr. Aksoy are free on `Mon 09:00–11:00`. Our scheduler tries preferred morning slots first and places `SENG401-T` at `Mon 09:00–11:00` and `SENG401-L` at `Mon 11:00–13:00` with zero warnings.

---

## 3. Functional Requirements

*Priority: Must = required by the assignment · Should = preference or recommended feature.*

| ID | Group | Requirement | Priority | Source | Screen |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **FR-01** | Data loading | The system shall read course data (code, title, year, instructor ID, theory hours, laboratory hours, number of students) from `data/courses.csv`. | Must | §3.1, §3.7 | Screen 2 |
| **FR-02** | Data loading | If a record contains an invalid value or wrong field count, the system shall skip the record and display a warning with the file name, line number and invalid value, without terminating. | Must | §3.7 | Screen 2 |
| **FR-03** | Data loading | The system shall read instructor data (ID, name, unavailable periods, preferred teaching time) from `data/instructors.txt`. | Must | §3.2, §3.7 | Screen 2 |
| **FR-04** | Automatic generation | The system shall automatically assign every schedulable session to a day, start time and room so that all hard constraints `HC-01`–`HC-09` are satisfied. | Must | §3.8 | Screen 3 |
| **FR-05** | Conflict handling | Before every assignment (automatic or manual), the system shall check `HC-01`–`HC-09` using a shared check and reject any slot and room combination that violates any of them. | Must | §3.5, §3.8, §3.9 | Screens 3, 6 |
| **FR-06** | Viewing | The system shall display the weekly timetable of a selected year group (`1–4`) as a 5-day × 8-slot grid, followed by session details and that year group's unscheduled sessions. | Must | §3.9, §3.11 | Screen 4 |
| **FR-07** | Classroom request | For a selected `NO ROOM` session, the system shall generate a formal classroom request email draft stating the course code and title, number of students, required room type and suggested time. | Must | §3.10 | Screen 7 |
| **FR-08** | Output | The system shall save the timetables of all year groups, unscheduled sessions and warnings to `output/timetable.txt`, and export all sessions to `output/timetable.csv`. | Should | §3.11 | Option 8 |
| **FR-09** | Data loading | The system shall read room data (ID, type, capacity, unavailable periods) from `data/rooms.csv`. | Must | §3.4, §3.7 | Screen 2 |
| **FR-10** | Data loading | The system shall read special requests from `data/constraints.txt` and classify each one as `MANDATORY` or `PREFERRED`. | Must | §3.6, §3.7 | Screen 2 |
| **FR-11** | Data loading | If an input file is missing, the system shall display an error message naming the file and continue reading the remaining files. | Must | §3.7 | Screen 2 |
| **FR-12** | Data loading | If a record refers to a course, instructor or room that does not exist, the system shall ignore the record and display a warning. | Must | §3.7 | Screen 2 |
| **FR-13** | Automatic generation | The system shall create from each course one theory session (`-T`) and/or one laboratory session (`-L`) for blocks with hours > 0, each placed whole in consecutive slots on one day. | Must | §3.3 | Screen 3 |
| **FR-14** | Automatic generation | The system shall process mandatory fixed-time requests before all other sessions and place such a session only at the requested day and time. | Must | §3.6, §3.8 | Screen 3 |
| **FR-15** | Conflict handling | When a time slot and room combination is rejected, the system shall try the next suitable room for the same slot and then the next candidate slot, until a valid combination is found or all combinations have been tried. | Must | §3.8 | Screen 3 |
| **FR-16** | Conflict handling | If no valid combination exists, the system shall leave the session unscheduled and record its problem type (`NO ROOM` or `CONSTRAINT`) and the reason. | Must | §3.8, §3.10 | Screens 3, 5 |
| **FR-17** | Conflict handling | When a soft constraint cannot be satisfied, the system shall keep the assignment and record a warning naming the `SC-xx` code. | Should | §3.5.2 | Screens 3, 5 |
| **FR-18** | Automatic generation | After generation, the system shall display one result line per session (`[OK]`, `[FAIL]` or `[WARN]`) grouped by Step 1/2 and Step 2/2, followed by a summary of totals. | Must | §3.8 | Screen 3 |
| **FR-19** | Viewing | The system shall display all scheduled sessions with session name, course title, year group, instructor, day, start–end time and room. | Must | §3.9, §3.11 | Option 4 |
| **FR-20** | Viewing | The system shall display unscheduled sessions with year, hours, students, problem type (`NO ROOM` / `CONSTRAINT`) and reason, followed by soft-constraint warnings. | Must | §3.9, §3.10 | Screen 5 |
| **FR-21** | Modification | The system shall allow the coordinator to move a session to a new day, start time and room, reject the change with the violated `HC-xx` code if a hard constraint fails, keep the old assignment, and offer to try another option. | Must | §3.9 | Screen 6 |
| **FR-22** | Modification | If a manual change satisfies all hard constraints but violates a soft constraint, the system shall display the `SC-xx` warning(s) and apply the change only after the coordinator confirms (`y/n`). | Should | §3.9 | Screen 6 |
| **FR-23** | Modification | The system shall allow the coordinator to remove the assignment of a session, moving it back to the unscheduled list. | Must | §3.9 | Screen 6 |
| **FR-24** | Classroom request | When the coordinator confirms (`y/n`), the system shall save the email draft to `output/classroom_request_<courseCode>.txt`. | Must | §3.10 | Screen 7 |
| **FR-25** | Automatic generation | The system shall allow the coordinator to regenerate the timetable; regeneration clears all previous assignments and warnings first. | Should | §3.9 | Option 2 |
| **FR-26** | Classroom request | For a `NO ROOM` session, the system shall suggest the first candidate slot in which both its year group and its instructor are free. | Should | §3.10 | Screen 7 |

---

## 4. Scheduling Constraints

### 4.1 Hard Constraints (must never be violated)

| ID | Constraint | Rule | Data needed | Violation message |
| :--- | :--- | :--- | :--- | :--- |
| **HC-01** | Instructor conflict | An instructor cannot teach two overlapping sessions on the same day. | Course instructor; slots of all scheduled sessions of that instructor | `HC-01 Instructor conflict: Dr. Kaya already teaches SENG101-T on Mon 09:00-12:00` |
| **HC-02** | Room conflict | A room cannot host two overlapping sessions on the same day. | Room ID; slots of all scheduled sessions in that room | `HC-02 Room conflict: B202 is used by SENG401-L on Mon 11:00-13:00` |
| **HC-03** | Year-group conflict | Two sessions belonging to the same year group cannot overlap. | Course year group; slots of all scheduled sessions of that year group | `HC-03 Year-group conflict: Year 2 already has SENG201-T on Mon 12:00-15:00` |
| **HC-04** | Working hours | Every session must be on Mon–Fri, start at `09:00` or later, and finish by `17:00`. | Day, start hour, session length | `HC-04 Working hours: SENG203-T (3 h) cannot start at 15:00; sessions must be Mon-Fri 09:00-17:00` |
| **HC-05** | Room capacity | Room capacity must be `>=` estimated number of students. | Course student count; room capacity | `HC-05 Room capacity: B201 (capacity 30) is too small for SENG201-L (55 students)` |
| **HC-06** | Room type | Theory sessions require `CLASSROOM`; laboratory sessions require `LABORATORY`. | Session type; room type | `HC-06 Room type: SENG201-L requires a Laboratory, but A101 is a Classroom` |
| **HC-07** | Instructor availability | A session cannot overlap any unavailable period of its instructor (including mandatory `UNAVAILABLE_DAY` requests). | Instructor unavailable slots (`instructors.txt` + `constraints.txt`); candidate slot | `HC-07 Instructor availability: Dr. Sahin is unavailable on Friday` |
| **HC-08** | Fixed-time / specific-room requirements | Mandatory `FIXED_TIME` sessions must be placed only at the requested slot; mandatory `SPECIFIC_ROOM` sessions must use only the requested room. | Mandatory `FIXED_TIME` and `SPECIFIC_ROOM` requests | `HC-08 Fixed time: SENG305-T must be on Fri 09:00-12:00` / `HC-08 Specific room: SENG401-L must use room B202` |
| **HC-09** | Room availability | A room cannot be assigned during any hour in which it is marked unavailable. | Room unavailable slots (`rooms.csv`); candidate slot | `HC-09 Room availability: A102 is unavailable on Thu 09:00-11:00` |

### 4.2 Soft Constraints (preferences; violation produces a warning)

| ID | Constraint | How the system considers it | Warning format |
| :--- | :--- | :--- | :--- |
| **SC-01** | Theory before laboratory | Slots after the course's scheduled theory block are tried first; skipped for courses with `LAB_BEFORE_THEORY`. | `SC-01 SENG401-L is placed before SENG401-T (Mon 11:00-13:00 < Mon 14:00-16:00)` |
| **SC-02** | Instructor preferences & preferred requests | Slots matching `MORNING`/`AFTERNOON` and `PREFERRED` requests are tried first; fallback placement records a warning. | `SC-02 SENG401-T: Dr. Aksoy prefers morning hours; placed at Mon 12:00-14:00` |
| **SC-03** | Avoiding unnecessary gaps | Slots are searched chronologically from `09:00`; any gap created between same-year sessions on the same day produces a warning. | `SC-03 Year 4 will have a 1-hour gap on Monday (13:00-14:00)` |
| **SC-04** | Consecutive teaching hours | Every session block is placed in consecutive slots by construction (`FR-13`). | None (always satisfied) |

### 4.3 Special Scheduling Requests

| Request type | Example | Mandatory / Preferred | Handling |
| :--- | :--- | :--- | :--- |
| `FIXED_TIME` | `FIXED_TIME \| SENG301 \| T \| Wed 13-16 \| MANDATORY` | Both | Mandatory: processed first, never relocated (`HC-08`). Preferred: tried in Tier 0; fallback logs `SC-02`. |
| `SPECIFIC_ROOM` | `SPECIFIC_ROOM \| SENG401 \| L \| B202 \| MANDATORY` | Both | Mandatory: only requested room is tried (`HC-08`). Preferred: requested room tried first; fallback logs `SC-02`. |
| `UNAVAILABLE_DAY` | `UNAVAILABLE_DAY \| SENG201 \| - \| Fri \| MANDATORY` | Both | Mandatory: added as `09:00–17:00` instructor unavailability (`HC-07`). Preferred: avoided in Tier 1–2; fallback logs `SC-02`. |
| `LAB_BEFORE_THEORY` | `LAB_BEFORE_THEORY \| SENG203 \| - \| - \| PREFERRED` | Preferred | Exempts the course from `SC-01` ordering and warnings. |

---

## 5. Input Data Requirements

Three datasets are provided under `data/`:
- `data/` — default assignment dataset (includes deliberate faulty lines `"three"` and `SENG499`, `HC-05` room shortages, and `SENG305-T` `HC-07` conflict).
- `data/clean/` — fully valid dataset where 10/10 sessions schedule with 0 warnings.
- `data/stress/` — 10 courses (15 sessions) with tight room/instructor availability triggering `HC-05`, `HC-07`, `HC-08`, `HC-09`, and `SC-02` warnings.

| File | Format | Fields | Validation rules |
| :--- | :--- | :--- | :--- |
| `courses.csv` | CSV (`,` separated, header on line 1) | `code,title,year,instructorId,theoryHours,labHours,students` | 7 fields; unique non-empty code; non-empty title; `year` 1–4; `theoryHours >= 0`, `labHours >= 0`, not both 0; `students > 0`; `instructorId` exists in `instructors.txt`. |
| `instructors.txt` | TXT (`\|` separated, `#` comments) | `instructorId \| name \| unavailable periods \| preferred time` | 4 fields; unique non-empty ID; non-empty name; unavailable periods empty/`NONE` or `;`-separated `Day` / `Day HH-HH` (`09 <= start < end <= 17`); preferred time in `{MORNING, AFTERNOON, NONE}`. |
| `rooms.csv` | CSV (`,` separated, header on line 1) | `roomId,type,capacity,unavailable periods` | 4 fields; unique non-empty ID; type in `{CLASSROOM, LABORATORY}`; `capacity > 0`; unavailable periods same format as `instructors.txt`. |
| `constraints.txt` | TXT (`\|` separated, `#` comments) | `requestType \| courseCode \| session (T,L,-) \| value \| priority` | 5 fields; valid `RequestType`; existing `courseCode`; valid session; value matches type (`FIXED_TIME` length must equal session hours; `SPECIFIC_ROOM` must exist); priority in `{MANDATORY, PREFERRED}`. |

---

## 6. Output Requirements

| Output | Content | Screen | File |
| :--- | :--- | :--- | :--- |
| **Generation log** | Step 1/2 & Step 2/2 lines (`[OK]`, `[FAIL]`, `[WARN]`) and summary counts | Yes | No |
| **Weekly timetable per year group** | 5 × 8 grid, session details, unscheduled sessions of that year | Yes | `output/timetable.txt` |
| **All scheduled sessions** | Table of session, title, year, instructor, day/time, room | Yes | `output/timetable.txt` & `output/timetable.csv` |
| **Unscheduled sessions & warnings** | Numbered table (`NO ROOM` / `CONSTRAINT` + reason) and `[WARN]` list | Yes | `output/timetable.txt` & `output/timetable.csv` |
| **Classroom request email draft** | Formal request with course, session, students, room type, suggested time | Yes | `output/classroom_request_<CODE>.txt` |

---

## 7. Non-Functional Requirements

| ID | Category | Requirement |
| :--- | :--- | :--- |
| **NFR-01** | Reliability | The system shall never terminate unexpectedly on invalid file data or invalid console input; it shall display an understandable message instead. |
| **NFR-02** | Usability | The system shall reject any invalid menu choice (non-numeric or outside `0–8`) with a clear message and redisplay the menu. |
| **NFR-03** | Performance | The system shall generate the timetable for the sample data within 5 seconds on a standard laptop. |
| **NFR-04** | Portability | The system shall compile and run with plain `javac` and `java` (JDK 17+) using only the Java standard library, supported by `run.bat` and `run.sh`. |
| **NFR-05** | Usability | Every constraint violation, soft warning and input error message shall include the constraint code (`HC-xx` / `SC-xx`) or the file name and line number. |

---

## 8. Changes from v2 to Final

| Section / ID | Change | Reason |
| :--- | :--- | :--- |
| **§2.3, NFR-04** | Updated to JDK 17+ (verified on JDK 21) and added `run.bat` / `run.sh` | Satisfy portability and one-command execution from clean clone |
| **§2.4** | Added explicit documentation of the 3 sample-screen inconsistencies in Assignment §4 and confirmed 7-column `courses.csv` + 2-value `ProblemType` | Explain why our valid output intentionally differs from the illustrative screens |
| **FR-08, §6** | Added `output/timetable.csv` export alongside `output/timetable.txt` | Provide both human-readable and spreadsheet-friendly exports |
| **FR-21** | Added retry loop (`Try another option? (y/n)`) on rejected manual moves | Match Screen 6 workflow for live demonstration |
| **§5** | Added `data/clean/` and `data/stress/` datasets | Enable demonstrating both a 100%-scheduled run and a multi-constraint stress run |

---

## AI-Use Declaration

| Tool | Used for | How we checked the result |
| :--- | :--- | :--- |
| **Antigravity AI assistant** | Revising SRS v2 into SRS Final, checking traceability against all three assignment PDFs, and documenting the sample-screen inconsistencies | Both team members reviewed every requirement, verified every input/output format against the running Java code, and confirmed every test ID in `docs/testing/Test-Results.md`. |
