# Software Design Document (SDD) — Final

## Cover

| Field | Value |
| :--- | :--- |
| **Project** | Department Course Timetable Management System |
| **Document** | Software Design Document (SDD) |
| **Version** | Final |
| **Related SRS version** | Final (`docs/requirements/SRS-final.md`) |
| **Date** | 20.12.2026 |
| **Team** | Arda Güneş (`ardagunes1907`) · Elif Eylül Keskin (`keskinelifeylul`) |
| **Member 1** | Arda Güneş · `ardagunes1907` |
| **Member 2** | Elif Eylül Keskin · `keskinelifeylul` |
| **Repository** | https://github.com/keskinelifeylul/Department-Course-Timetable-Management-System- |

## Revision History

| Version | Date | Author(s) | Summary of changes |
| :--- | :--- | :--- | :--- |
| **v1** | 30.10.2026 | Arda Güneş, Elif Eylül Keskin | Initial class diagram and scheduling flowchart |
| **v2** | 10.11.2026 | Arda Güneş, Elif Eylül Keskin | Redrawn 17-type class diagram and 11-element flowchart; completed design decisions, UI and traceability |
| **Final** | 20.12.2026 | Arda Güneş, Elif Eylül Keskin | Synced UML class diagram and flowchart (GitHub-native Mermaid) line-by-line with the final Java code (`v4.0.0`): added `ConstraintChecker.checkSlot/checkRoom/checkSpecificRoom/checkPreferredRoom`, `Scheduler.buildCandidateSlots/suggestSlot`, `TimeSlot.getFullDayName/formatHours`, `ReportGenerator.build*/saveTimetableCsv`; updated all traceability rows to `tested (Final)` |

---

## 1. Introduction

This Software Design Document describes the final architecture, classes, design decisions, scheduling algorithm, conflict handling, and requirements traceability of the **Department Course Timetable Management System**. Every class, attribute, method signature, and algorithm step in this document matches the final Java source code in `src/`.

---

## 2. System Overview

| Subsystem | Classes | Responsibility |
| :--- | :--- | :--- |
| **User interface** | `Main`, `ConsoleMenu` | Entry point, 9-option console menu (Screen 1), input validation, and invoking operations. |
| **Input loading** | `DataLoader` | Reads and validates the four external CSV/TXT files, builds domain objects, and collects warnings (Screen 2). |
| **Domain model** | `Course`, `Instructor`, `Room`, `Session`, `TimeSlot`, `SpecialRequest`, plus enums `SessionType`, `RoomType`, `RequestType`, `ProblemType` | Plain Java data objects answering focused questions about themselves (`Room.isSuitableFor`, `Instructor.isAvailable`, `Instructor.prefers`, `TimeSlot.overlaps`). |
| **Scheduling & constraints** | `Scheduler`, `ConstraintChecker`, `Timetable` | Rule-based automatic scheduler, shared hard/soft constraint checker (`HC-01`–`HC-09`, `SC-01`–`SC-04`), and single-source-of-truth timetable store. |
| **Reporting & file output** | `ReportGenerator` | Formats year grids, session lists, unscheduled/warning reports, classroom request email drafts, and saves TXT/CSV files to `output/`. |

---

## 3. UML Class Diagram

The Mermaid class diagram below matches the final Java implementation in `src/` line by line (13 classes + 4 enumerations). `Scheduler` and `ConstraintChecker` implement the automatic scheduling algorithm and shared constraint checks.

```mermaid
classDiagram
    class Main {
        +main(args: String[]) void
    }

    class ConsoleMenu {
        -OUTPUT_DIR: String$
        -scanner: Scanner
        -dataDir: String
        -loader: DataLoader
        -timetable: Timetable
        -scheduler: Scheduler
        -reports: ReportGenerator
        -dataLoaded: boolean
        +ConsoleMenu(dataDir: String)
        +run() void
        -printMenu() void
        -loadData() void
        -generateTimetable() void
        -viewYearTimetable() void
        -viewAllSessions() void
        -viewUnscheduled() void
        -modifyAssignment() void
        -classroomRequest() void
        -saveToFile() void
    }

    class DataLoader {
        -instructors: HashMap~String, Instructor~
        -courses: HashMap~String, Course~
        -rooms: HashMap~String, Room~
        -requests: ArrayList~SpecialRequest~
        -warnings: ArrayList~String~
        +loadAll(dataDir: String) boolean
        -loadInstructors(path: String) void
        -loadCourses(path: String) void
        -loadRooms(path: String) void
        -loadRequests(path: String) void
        -parseSlots(text: String) ArrayList~TimeSlot~
        +getInstructors() HashMap~String, Instructor~
        +getCourses() HashMap~String, Course~
        +getRooms() HashMap~String, Room~
        +getRequests() ArrayList~SpecialRequest~
        +getWarnings() ArrayList~String~
    }

    class Scheduler {
        -timetable: Timetable
        -checker: ConstraintChecker
        -rooms: ArrayList~Room~
        -requests: ArrayList~SpecialRequest~
        -log: ArrayList~String~
        -lastRejectedCount: int
        -lastFailureReason: String
        -lastFailureOnlyRoomBusy: boolean
        +generateTimetable() void
        -scheduleFixedSessions() void
        -sortSessions() ArrayList~Session~
        -scheduleSession(s: Session) boolean
        -buildCandidateSlots(s: Session) ArrayList~TimeSlot~
        -findRoom(s: Session, slot: TimeSlot) Room
        +hasSuitableRoom(s: Session) boolean
        +suggestSlot(s: Session) TimeSlot
        +getLog() ArrayList~String~
    }

    class ConstraintChecker {
        -timetable: Timetable
        -requests: ArrayList~SpecialRequest~
        +checkHard(s: Session, slot: TimeSlot, r: Room) ArrayList~String~
        +checkSlot(s: Session, slot: TimeSlot) ArrayList~String~
        +checkRoom(s: Session, slot: TimeSlot, r: Room) ArrayList~String~
        +checkSoft(s: Session, slot: TimeSlot) ArrayList~String~
        +checkPreferredRoom(s: Session, r: Room) String
        -checkInstructorConflict(s: Session, slot: TimeSlot) String
        -checkRoomConflict(s: Session, slot: TimeSlot, r: Room) String
        -checkYearGroupConflict(s: Session, slot: TimeSlot) String
        -checkWorkingHours(s: Session, slot: TimeSlot) String
        -checkRoomCapacity(s: Session, r: Room) String
        -checkRoomType(s: Session, r: Room) String
        -checkInstructorAvailability(s: Session, slot: TimeSlot) String
        -checkFixedTime(s: Session, slot: TimeSlot) String
        -checkSpecificRoom(s: Session, r: Room) String
        -checkRoomAvailability(slot: TimeSlot, r: Room) String
    }

    class ReportGenerator {
        -timetable: Timetable
        +printYearTimetable(year: int) void
        +printAllSessions() void
        +printUnscheduled() void
        +buildYearTimetable(year: int) String
        +buildAllSessions() String
        +buildUnscheduled() String
        +createEmailDraft(s: Session, slot: TimeSlot) String
        +saveTimetable(path: String) boolean
        +saveTimetableCsv(path: String) boolean
        +saveText(path: String, text: String) boolean
    }

    class Timetable {
        -sessions: ArrayList~Session~
        -warnings: ArrayList~String~
        +addSession(s: Session) void
        +getScheduled() ArrayList~Session~
        +getUnscheduled() ArrayList~Session~
        +getByYear(year: int) ArrayList~Session~
        +findSession(name: String) Session
        +addWarning(w: String) void
        +clearAssignments() void
    }

    class Course {
        -code: String
        -title: String
        -year: int
        -instructor: Instructor
        -theoryHours: int
        -labHours: int
        -students: int
        -sessions: ArrayList~Session~
        +createSessions() ArrayList~Session~
        +getTotalHours() int
    }

    class Instructor {
        -instructorId: String
        -name: String
        -unavailableSlots: ArrayList~TimeSlot~
        -preferredTime: String
        -courses: ArrayList~Course~
        +isAvailable(slot: TimeSlot) boolean
        +prefers(slot: TimeSlot) boolean
        +addUnavailableSlot(slot: TimeSlot) void
        +addCourse(course: Course) void
    }

    class Room {
        -roomId: String
        -type: RoomType
        -capacity: int
        -unavailableSlots: ArrayList~TimeSlot~
        +isSuitableFor(session: Session) boolean
        +isAvailable(slot: TimeSlot) boolean
        +addUnavailableSlot(slot: TimeSlot) void
    }

    class SpecialRequest {
        -type: RequestType
        -courseCode: String
        -sessionType: SessionType
        -slot: TimeSlot
        -roomId: String
        -mandatory: boolean
        +appliesTo(session: Session) boolean
        +isMandatory() boolean
    }

    class Session {
        -course: Course
        -type: SessionType
        -hours: int
        -slot: TimeSlot
        -room: Room
        -problemType: ProblemType
        -problemReason: String
        +getName() String
        +getRequiredRoomType() RoomType
        +assign(slot: TimeSlot, room: Room) void
        +unassign() void
        +markUnscheduled(p: ProblemType, reason: String) void
        +isScheduled() boolean
    }

    class TimeSlot {
        +DAY_NAMES: String[]$
        +FULL_DAY_NAMES: String[]$
        +FIRST_HOUR: int$
        +LAST_HOUR: int$
        -day: int
        -startHour: int
        -length: int
        +getEndHour() int
        +getFullDayName() String
        +formatHours() String
        +overlaps(other: TimeSlot) boolean
        +isWithinWorkingHours() boolean
    }

    class SessionType {
        <<enumeration>>
        THEORY
        LAB
    }

    class RoomType {
        <<enumeration>>
        CLASSROOM
        LABORATORY
    }

    class RequestType {
        <<enumeration>>
        FIXED_TIME
        SPECIFIC_ROOM
        UNAVAILABLE_DAY
        LAB_BEFORE_THEORY
    }

    class ProblemType {
        <<enumeration>>
        NO_ROOM
        CONSTRAINT
    }

    Main ..> ConsoleMenu : creates
    ConsoleMenu "1" *-- "1" DataLoader
    ConsoleMenu "1" *-- "1" Timetable
    ConsoleMenu "1" *-- "1" ReportGenerator
    ConsoleMenu "1" o-- "0..1" Scheduler

    DataLoader "1" --> "*" Course : loads
    DataLoader "1" --> "*" Instructor : loads
    DataLoader "1" --> "*" Room : loads
    DataLoader "1" --> "*" SpecialRequest : loads

    Scheduler "1" --> "1" ConstraintChecker : uses
    Scheduler "1" --> "1" Timetable : fills
    Scheduler "*" --> "*" Room
    Scheduler "*" --> "*" SpecialRequest

    ConstraintChecker "1" --> "1" Timetable
    ConstraintChecker "*" --> "*" SpecialRequest

    ReportGenerator "1" --> "1" Timetable : reads
    Timetable "1" o-- "*" Session

    Course "1" *-- "1..2" Session : consists of
    Course "*" --> "1" Instructor : taught by

    Instructor "1" *-- "*" TimeSlot : unavailable
    Room "1" *-- "*" TimeSlot : unavailable
    SpecialRequest "*" --> "0..1" TimeSlot

    Session "*" --> "0..1" Room : placed in
    Session "*" --> "0..1" TimeSlot : scheduled at
    Session --> SessionType
    Session --> ProblemType
    Room --> RoomType
    SpecialRequest --> RequestType
```

---

## 4. Class Descriptions

| Class | Responsibility (one sentence) |
| :--- | :--- |
| `Main` | Starts the application with the default `data` folder or a command-line folder argument and runs `ConsoleMenu`. |
| `ConsoleMenu` | Displays the 9-option main menu, validates all user input, and dispatches each option to the corresponding service class. |
| `DataLoader` | Reads and validates `instructors.txt`, `courses.csv`, `rooms.csv`, and `constraints.txt`, creating domain objects and collecting warnings. |
| `Course` | Represents one department course and splits its theory and laboratory hours into 1–2 `Session` blocks. |
| `Instructor` | Stores an instructor's identity, courses, unavailable time slots (`isAvailable`), and morning/afternoon preference (`prefers`). |
| `Room` | Stores a classroom or laboratory and checks whether it fits a session (`isSuitableFor`) and is free at a slot (`isAvailable`). |
| `Session` | Represents one theory (`-T`) or lab (`-L`) block and stores either its assigned slot/room or its unscheduled problem type and reason. |
| `TimeSlot` | Value object representing a day (`0–4`), start hour (`9–16`), and length (hours) with overlap, working-hour, and formatting helpers. |
| `SpecialRequest` | Represents one `MANDATORY` or `PREFERRED` rule from `constraints.txt` and checks whether it applies to a given session. |
| `Timetable` | Holds all sessions and soft-constraint warnings as the single source of truth and provides filtered views (`getScheduled`, `getUnscheduled`, `getByYear`). |
| `Scheduler` | Runs the two-step greedy automatic scheduling algorithm, records the generation log, and suggests free slots for classroom requests. |
| `ConstraintChecker` | Evaluates all hard (`HC-01`–`HC-09`) and soft (`SC-01`–`SC-04`) constraints for both automatic scheduling and manual modification. |
| `ReportGenerator` | Formats year-group grids, session lists, unscheduled/warning reports, and classroom request email drafts, and saves TXT/CSV files to `output/`. |
| `SessionType`, `RoomType`, `RequestType`, `ProblemType` | Enumerations providing type-safe constants for session kinds, room kinds, request kinds, and unscheduled problem categories. |

---

## 5. Design Decisions

Each decision follows the four-part format from the Term Project Guide (Question, Options, Choice, Reason).

| Question | Options considered | Our choice | Reason |
| :--- | :--- | :--- | :--- |
| **How is the timetable stored?** | (A) 2D array `Session[5][8]` per year group; (B) One `ArrayList<Session>` where each `Session` holds its own `TimeSlot` and `Room`; (C) Both kept in sync. | **(B) One `ArrayList<Session>` in `Timetable`.** | Single source of truth: adding, moving, or removing an assignment updates one object with zero risk of arrays drifting out of sync. With department-scale data (10–30 sessions), filtering the list is instantaneous (`NFR-03`). |
| **How is a course split into sessions?** | (A) One-hour pieces; (B) One theory block (`-T`) and/or one lab block (`-L`) per course. | **(B) Separate `-T` and `-L` `Session` blocks via `Course.createSessions()`.** | Directly satisfies `FR-13` and `SC-04` (consecutive hours by construction) and matches the `-T`/`-L` naming in Screens 3–7. |
| **How is a time slot represented?** | (A) Strings like `"Mon 09-12"`; (B) A `TimeSlot` value class with `int day`, `int startHour`, `int length`. | **(B) `TimeSlot` value class.** | Reused uniformly for session placements, instructor/room unavailability, and fixed-time requests; integer comparisons make `overlaps()` and `isWithinWorkingHours()` trivial and bug-free. |
| **How are hard constraints checked across automatic and manual paths?** | (A) Duplicate checks in `Scheduler` and `ConsoleMenu`; (B) One shared `ConstraintChecker` class with `checkHard()`, `checkSlot()`, `checkRoom()` and one private method per HC. | **(B) Single shared `ConstraintChecker`.** | Guarantees manual edits (Option 6) enforce the exact same `HC-01`–`HC-09` rules as automatic scheduling (`FR-05`, `FR-21`), and keeps each rule easy to test and explain. |
| **How are soft constraints handled?** | (A) Numerical weighted scoring / optimization; (B) Tiered candidate-slot ordering (`buildCandidateSlots`) + `checkSoft()` warnings. | **(B) Tiered ordering + warnings (no scoring).** | The assignment states a basic preference approach is sufficient. Tier 0–3 ordering satisfies preferences naturally whenever possible and logs exact `SC-xx` warnings otherwise. |
| **How are screen views and saved files kept consistent?** | (A) Separate printing and file-writing logic; (B) `ReportGenerator.build*()` methods used by both `print*()` and `saveTimetable()`. | **(B) Shared `build*()` text builders.** | Guarantees `output/timetable.txt` matches Screens 4 and 5 identically, with no duplicated formatting code. |

---

## 6. Automatic Scheduling Algorithm

### 6.1 Answers to the Six Algorithm Questions

1. **In what order are sessions processed?**
   Mandatory `FIXED_TIME` sessions are processed **first** (Step 1/2). Remaining sessions (Step 2/2) are ordered by **student count descending** (largest classes need the scarcest rooms), then **theory before lab** within the same course (so `SC-01` can place the lab after its theory), then **duration descending** (longer consecutive blocks are harder to fit), then alphabetically by session name.
2. **How are candidate time slots selected?**
   `buildCandidateSlots()` scans Monday–Friday, `09:00` to `17:00 - length`, and groups slots into four priority tiers: **Tier 0** preferred `FIXED_TIME` slot; **Tier 1** slots matching instructor preference (`MORNING`/`AFTERNOON`), avoiding preferred unavailable days, and (for labs without `LAB_BEFORE_THEORY`) starting at or after the course's scheduled theory block; **Tier 2** slots satisfying lab-after-theory and preferred day; **Tier 3** all remaining working-hour slots.
3. **How are suitable rooms selected?**
   If a mandatory `SPECIFIC_ROOM` request applies, **only** that room is tried. Otherwise, `getSuitableRoomsSorted()` filters rooms where `Room.isSuitableFor(s)` holds (correct `RoomType` and `capacity >= students`) and sorts by **capacity ascending** (smallest sufficient room first, preserving larger rooms for bigger classes). A `PREFERRED` `SPECIFIC_ROOM` is moved to index 0.
4. **How are scheduling constraints checked?**
   For each candidate `(slot, room)`, `ConstraintChecker.checkHard(s, slot, room)` runs `checkSlot()` (`HC-04`, `HC-01`, `HC-03`, `HC-07`, `HC-08` fixed time) and `checkRoom()` (`HC-06`, `HC-05`, `HC-02`, `HC-09`, `HC-08` specific room). The placement is accepted **only** when the violation list is empty. On acceptance, `checkSoft()` and `checkPreferredRoom()` record any `SC-01`–`SC-03` warnings.
5. **How are conflicts handled, and which alternatives are tried?**
   On a violation, the rejected attempt is counted and the next suitable room for the same slot is tried; if no room works at that slot, the next candidate slot in tier order is tried. Already placed sessions are never moved (no backtracking). Mandatory fixed-time sessions are never moved to another slot.
6. **When does the algorithm decide that a session cannot be assigned?**
   - **Immediately** before slot search if `hasSuitableRoom(s)` is false (`NO_ROOM`, `HC-05`) or if a mandatory `SPECIFIC_ROOM` does not fit type/capacity (`CONSTRAINT`).
   - **After trying the fixed slot** if a mandatory `FIXED_TIME` session fails any hard constraint (`CONSTRAINT`, or `NO_ROOM` if only room occupancy failed).
   - **After exhausting all candidate slots and rooms** (`NO_ROOM` if every failure was room busy/unavailable `HC-02`/`HC-09`; otherwise `CONSTRAINT` with the violated rule).

### 6.2 Scheduling Algorithm Flowchart

Contains all **11 required elements** (numbered `[1]`–`[11]`), decision diamonds with exact `yes` / `no` exits, and explicit loops.

```mermaid
flowchart TD
    Start(["Start"]) --> LoadData[/"[1] Load input data: courses, instructors, rooms, requests"/]
    LoadData --> CreateSessions["Create -T / -L sessions and clear previous assignments"]
    CreateSessions --> IdentifyFixed["[2] Identify mandatory FIXED_TIME sessions"]
    IdentifyFixed --> MoreFixed{"Another fixed-time session?"}

    MoreFixed -- "yes" --> CheckFixed["[6] Check HC-01..HC-09 at requested slot for each suitable room"]
    CheckFixed --> ValidFixed{"[7] Valid room found (no conflict)?"}
    ValidFixed -- "yes" --> RecordFixed["[9] Record assignment; checkSoft() -> warnings"]
    ValidFixed -- "no" --> FailFixed["[10] Mark unscheduled (CONSTRAINT or NO ROOM); do not move"]
    RecordFixed --> MoreFixed
    FailFixed --> MoreFixed

    MoreFixed -- "no" --> SortRem["Sort remaining sessions (students desc, theory before lab, hours desc)"]
    SortRem --> MoreSessions{"[3] Another unscheduled session?"}

    MoreSessions -- "yes" --> HasRoom{"Any suitable room exists? (HC-05, HC-06)"}
    HasRoom -- "no" --> MarkNoRoom["[10] Mark unscheduled: NO ROOM (early exit)"]
    MarkNoRoom --> MoreSessions

    HasRoom -- "yes" --> BuildSlots["Build tiered candidate slots (preferred first)"]
    BuildSlots --> NextSlot["[4] Take next candidate time slot"]
    NextSlot --> SlotLeft{"Slot left to try?"}
    SlotLeft -- "no" --> MarkAfterAll["[10] Mark unscheduled: NO ROOM (if room-only) else CONSTRAINT"]
    MarkAfterAll --> MoreSessions

    SlotLeft -- "yes" --> NextRoom["[5] Take next suitable room (smallest first / requested only)"]
    NextRoom --> RoomLeft{"Room left to try?"}
    RoomLeft -- "no" --> NextSlot
    RoomLeft -- "yes" --> CheckHard["[6] ConstraintChecker.checkHard(session, slot, room)"]
    CheckHard --> Conflict{"[7] Conflict found?"}
    Conflict -- "yes" --> TryAlt["[8] Try alternative: increment rejected count"]
    TryAlt --> NextRoom
    Conflict -- "no" --> RecordOK["[9] Record assignment; checkSoft() -> add SC warnings"]
    RecordOK --> MoreSessions

    MoreSessions -- "no" --> ReportUnsched[/"[10] Report unscheduled sessions (NO ROOM / CONSTRAINT) and warnings"/]
    ReportUnsched --> Summary[/"[11] Print summary: total, scheduled, unscheduled, warnings"/]
    Summary --> End(["End"])
```

### 6.3 Pseudocode

See also the detailed step-by-step walkthrough in `docs/design/algorithm-pseudocode.md` and `docs/algorithm-explanation.md`.

```text
generateTimetable():
    timetable.clearAssignments(); log.clear()
    log "Step 1/2: Processing fixed-time requests..."
    for each mandatory FIXED_TIME request r:
        s = matching session; fixedSlot = r.slot
        if no suitable room exists: s.markUnscheduled(NO_ROOM, "HC-05 ..."); continue
        room = findRoom(s, fixedSlot)
        if room != null:
            s.assign(fixedSlot, room); recordSoftWarnings(s, fixedSlot, room)
        else:
            s.markUnscheduled(NO_ROOM or CONSTRAINT, "Fixed time violates " + lastFailureReason)

    log "Step 2/2: Scheduling remaining sessions..."
    for each session s in sortSessions():
        if s already scheduled or failed: continue
        if mandatory SPECIFIC_ROOM fails suitability: s.markUnscheduled(CONSTRAINT, ...); continue
        if not hasSuitableRoom(s): s.markUnscheduled(NO_ROOM, "HC-05 ..."); continue
        for each slot in buildCandidateSlots(s):          // Tier 0 -> Tier 3
            room = findRoom(s, slot)                      // smallest suitable room first
            if room != null:
                s.assign(slot, room); recordSoftWarnings(s, slot, room); break
        if not s.isScheduled():
            mark unscheduled as NO_ROOM (room-only failures) or CONSTRAINT
```

### 6.4 Where Each Hard Constraint Is Checked

| ID | Constraint | Checked in (`Class.method`) | Status |
| :--- | :--- | :--- | :--- |
| **HC-01** | Instructor conflict | `ConstraintChecker.checkInstructorConflict()` (via `checkSlot`) | Implemented & Tested (Final) |
| **HC-02** | Room conflict | `ConstraintChecker.checkRoomConflict()` (via `checkRoom`) | Implemented & Tested (Final) |
| **HC-03** | Year-group conflict | `ConstraintChecker.checkYearGroupConflict()` (via `checkSlot`) | Implemented & Tested (Final) |
| **HC-04** | Working hours | `ConstraintChecker.checkWorkingHours()` → `TimeSlot.isWithinWorkingHours()` | Implemented & Tested (Final) |
| **HC-05** | Room capacity | `ConstraintChecker.checkRoomCapacity()` → `Room.isSuitableFor()` | Implemented & Tested (Final) |
| **HC-06** | Room type | `ConstraintChecker.checkRoomType()` → `Room.isSuitableFor()` | Implemented & Tested (Final) |
| **HC-07** | Instructor availability | `ConstraintChecker.checkInstructorAvailability()` → `Instructor.isAvailable()` | Implemented & Tested (Final) |
| **HC-08** | Fixed-time & specific-room | `ConstraintChecker.checkFixedTime()`, `checkSpecificRoom()`, `Scheduler.scheduleFixedSessions()` | Implemented & Tested (Final) |
| **HC-09** | Room availability | `ConstraintChecker.checkRoomAvailability()` → `Room.isAvailable()` | Implemented & Tested (Final) |

### 6.5 Algorithm Limitations

- **Greedy (no backtracking):** Failing to place a session with this simple greedy algorithm **does not prove that no valid timetable exists**. Moving an earlier session could free a slot, which the coordinator can do manually in Option `6`.
- **No global soft-constraint optimization:** Tiered slot ordering satisfies most preferences locally, but the algorithm does not compare alternative complete timetables to minimize total gaps (`SC-03`) or warnings.
- **Unmovable mandatory fixed times:** A `MANDATORY` `FIXED_TIME` request that conflicts with another hard constraint stays unscheduled until the coordinator resolves the conflict externally.
- **Physical room shortages (`NO ROOM`):** Sessions whose student count exceeds every matching room (e.g., `SENG101-L` with 70 students vs. max lab 50) require an external room via Option `7`.

---

## 7. Conflict Detection and Handling

| Conflict / Problem | Detected in | Algorithm / System reaction | User output |
| :--- | :--- | :--- | :--- |
| **Instructor / year-group conflict (`HC-01`, `HC-03`)** | `ConstraintChecker.checkSlot()` | Skips the slot and tries the next candidate slot; counts rejected attempts. | `(after N rejected attempts)` if resolved; else `[FAIL] ...` (`CONSTRAINT`). |
| **Room conflict / unavailable (`HC-02`, `HC-09`)** | `ConstraintChecker.checkRoom()` | Tries the next suitable room at the same slot, then the next slot. | Placed in alternative room/slot, or marked `NO ROOM` if all failures were room-only. |
| **No room of required type/capacity (`HC-05`, `HC-06`)** | `Scheduler.hasSuitableRoom()` → `Room.isSuitableFor()` | Exits early without scanning all 40 slots; marks `NO_ROOM`. | `[FAIL] SENG101-L HC-05: no laboratory with capacity >= 70`; appears in Option `7`. |
| **Fixed-time conflict (`HC-08` vs `HC-07` etc.)** | `Scheduler.scheduleFixedSessions()` | Never relocates the session; marks `CONSTRAINT` with the violated rule. | `[FAIL] SENG305-T Fixed time Fri 09:00-12:00 violates HC-07 ...`. |
| **Soft-constraint violation (`SC-01`–`SC-03`)** | `ConstraintChecker.checkSoft()`, `checkPreferredRoom()` | Auto: keeps placement and records `[WARN]`. Manual: displays `[!]` and asks `Apply the change anyway? (y/n)`. | `[WARN] SC-02 ...` in Screens 3 & 5; confirmation prompt in Screen 6. |
| **Manual edit conflict (`FR-21`)** | `ConsoleMenu.modifyAssignment()` → `ConstraintChecker.checkHard()` | Rejects the move, preserves old assignment, and prompts `Try another option? (y/n)`. | `[X] HC-xx ...` + `Modification REJECTED. The current assignment is kept.` |

---

## 8. User Interface Design

| Menu option | Action | Requirement IDs | `Class.method` called |
| :--- | :--- | :--- | :--- |
| **1. Load input data** | Reads the four files from `dataDir`, prints counts and warnings (Screen 2). | `FR-01`–`FR-03`, `FR-09`–`FR-13` | `ConsoleMenu.loadData()` → `DataLoader.loadAll()` |
| **2. Generate timetable automatically** | Clears assignments, runs Step 1/2 & Step 2/2, prints log and summary (Screen 3). | `FR-04`, `FR-05`, `FR-14`–`FR-18`, `FR-25` | `ConsoleMenu.generateTimetable()` → `Scheduler.generateTimetable()` |
| **3. View timetable by year group** | Prompts for year `1–4`, prints 5×8 grid, details, and unscheduled sessions (Screen 4). | `FR-06` | `ReportGenerator.printYearTimetable()` |
| **4. View all scheduled sessions** | Prints table of all scheduled sessions. | `FR-19` | `ReportGenerator.printAllSessions()` |
| **5. View unscheduled sessions and warnings** | Prints `NO ROOM`/`CONSTRAINT` table and soft warnings (Screen 5). | `FR-20` | `ReportGenerator.printUnscheduled()` |
| **6. Modify / remove an assignment** | Validates move via `checkHard()`/`checkSoft()` with retry loop, or removes assignment (Screen 6). | `FR-21`–`FR-23` | `ConsoleMenu.modifyAssignment()` → `ConstraintChecker.checkHard()`, `checkSoft()` |
| **7. Generate classroom request email** | Lists `NO ROOM` sessions, suggests free time, displays draft, saves on `(y/n)` (Screen 7). | `FR-07`, `FR-24`, `FR-26` | `ConsoleMenu.classroomRequest()` → `Scheduler.suggestSlot()`, `ReportGenerator.createEmailDraft()`, `saveText()` |
| **8. Save timetable to file** | Exports `output/timetable.txt` and `output/timetable.csv`. | `FR-08` | `ReportGenerator.saveTimetable()`, `saveTimetableCsv()` |
| **0. Exit** | Prints `"Goodbye."` and terminates cleanly. | `NFR-02` | `ConsoleMenu.run()` |

---

## 9. Requirements Traceability

| Requirement | Implemented in (`Class.method`) | Test case(s) | Status |
| :--- | :--- | :--- | :--- |
| **FR-01** | `DataLoader.loadCourses()` | `TC-01`, `TC-12` | tested (Final) |
| **FR-02** | `DataLoader.loadCourses/Instructors/Rooms/Requests()` | `TC-12` | tested (Final) |
| **FR-03** | `DataLoader.loadInstructors()` | `TC-06`, `TC-12` | tested (Final) |
| **FR-04** | `Scheduler.generateTimetable()`, `scheduleSession()` | `TC-01`, `TC-14` | tested (Final) |
| **FR-05** | `ConstraintChecker.checkHard()` | `TC-02`–`TC-07`, `TC-15`–`TC-17` | tested (Final) |
| **FR-06** | `ReportGenerator.printYearTimetable()` | `TC-19` | tested (Final) |
| **FR-07** | `ReportGenerator.createEmailDraft()` | `TC-11` | tested (Final) |
| **FR-08** | `ReportGenerator.saveTimetable()`, `saveTimetableCsv()` | `TC-19` | tested (Final) |
| **FR-09** | `DataLoader.loadRooms()` | `TC-05`, `TC-16` | tested (Final) |
| **FR-10** | `DataLoader.loadRequests()` | `TC-07`, `TC-08`, `TC-12` | tested (Final) |
| **FR-11** | `DataLoader.loadAll()` | `TC-12` | tested (Final) |
| **FR-12** | `DataLoader.loadCourses()`, `loadRequests()` | `TC-12` | tested (Final) |
| **FR-13** | `Course.createSessions()` | `TC-01` | tested (Final) |
| **FR-14** | `Scheduler.scheduleFixedSessions()` | `TC-07` | tested (Final) |
| **FR-15** | `Scheduler.scheduleSession()`, `findRoom()` | `TC-09` | tested (Final) |
| **FR-16** | `Session.markUnscheduled()`, `Scheduler.hasSuitableRoom()` | `TC-05`, `TC-10` | tested (Final) |
| **FR-17** | `ConstraintChecker.checkSoft()`, `checkPreferredRoom()` | `TC-08`, `TC-13`, `TC-14` | tested (Final) |
| **FR-18** | `Scheduler.getLog()`, `ConsoleMenu.generateTimetable()` | `TC-01`, `TC-14` | tested (Final) |
| **FR-19** | `ReportGenerator.printAllSessions()` | `TC-19` | tested (Final) |
| **FR-20** | `ReportGenerator.printUnscheduled()` | `TC-10` | tested (Final) |
| **FR-21** | `ConsoleMenu.modifyAssignment()`, `ConstraintChecker.checkHard()` | `TC-02`–`TC-04`, `TC-13`, `TC-15`–`TC-17` | tested (Final) |
| **FR-22** | `ConsoleMenu.modifyAssignment()`, `ConstraintChecker.checkSoft()` | `TC-08`, `TC-13` | tested (Final) |
| **FR-23** | `ConsoleMenu.modifyAssignment()`, `Session.markUnscheduled()` | `TC-13` | tested (Final) |
| **FR-24** | `ReportGenerator.saveText()` | `TC-11` | tested (Final) |
| **FR-25** | `Timetable.clearAssignments()`, `Scheduler.generateTimetable()` | `TC-01` | tested (Final) |
| **FR-26** | `Scheduler.suggestSlot()`, `ConsoleMenu.classroomRequest()` | `TC-11` | tested (Final) |
| **HC-01–HC-09** | `ConstraintChecker.checkHard()` (`checkSlot` + `checkRoom`) | `TC-02`–`TC-07`, `TC-14`–`TC-17` | tested (Final) |
| **NFR-01–NFR-05** | `DataLoader`, `ConsoleMenu`, `Scheduler`, `ConstraintChecker`, `run.bat`/`run.sh` | `TC-01`, `TC-12`, `TC-18` | tested (Final) |

---

## 10. Changes from v2 to Final

| Element | Change | Reason |
| :--- | :--- | :--- |
| **Diagrams (§3, §6.2)** | Converted to GitHub-native Mermaid `classDiagram` and `flowchart TD` synced line-by-line with the final `src/` files | Render directly on GitHub and reflect all V3/V4 methods accurately |
| **`ConstraintChecker`** | Split `checkHard()` into `checkSlot()` + `checkRoom()`, added `checkSpecificRoom()` and `checkPreferredRoom()` | Allows `Scheduler.suggestSlot()` (Option 7) to reuse exact time-slot constraint checks without duplicating logic |
| **`Scheduler`** | Added `buildCandidateSlots()` (Tier 0–3) and `suggestSlot()` | Implements preference-first slot search (`SC-01`/`SC-02`) and classroom request time suggestion (`FR-26`) |
| **`ReportGenerator`** | Added `buildYearTimetable/AllSessions/Unscheduled()` and `saveTimetableCsv()` | Single formatting source for screen + `output/timetable.txt`, plus CSV export (`FR-08`) |
| **`TimeSlot`** | Added `FULL_DAY_NAMES`, `getFullDayName()`, `formatHours()` | Clean formatting for formal classroom request emails and CSV export |

---

## AI-Use Declaration

| Tool | Used for | How we checked the result |
| :--- | :--- | :--- |
| **Antigravity AI assistant** | Drafting SDD Final, generating GitHub Mermaid diagrams from the final Java source code, and updating traceability tables | Both team members verified every class, field, method signature, multiplicity, and flowchart branch against the actual `.java` files in `src/`. |
