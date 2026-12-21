# Department Course Timetable Management System (SENG 271)

A stand-alone Java console application for a four-year Software Engineering department that loads course, instructor, room, and special-request data from external CSV and TXT files, automatically generates a conflict-free weekly timetable (`Mon–Fri`, `09:00–17:00`), validates manual modifications using the same hard-constraint checker, drafts classroom request emails for room shortages, and exports timetables to text and CSV files.

**Team:** Arda Güneş (`ardagunes1907`) · Elif Eylül Keskin (`keskinelifeylul`)

---

## Requirements

- **Java Development Kit (JDK) 17 or later** (compiled and verified on OpenJDK 21).
- **Standard Java library only** — no Maven, Gradle, database, or external libraries required.

---

## How to Compile and Run

From the repository root:

### Option A — Launch scripts (recommended)
- **Windows:**
  ```powershell
  .\run.bat
  ```
- **Linux / macOS / Git Bash:**
  ```bash
  ./run.sh
  ```

### Option B — Plain `javac` and `java`
```powershell
javac -encoding UTF-8 -d out src/*.java
java -cp out Main
```

### Selecting a different dataset
Pass a data directory path as the first argument:
```powershell
.\run.bat data/clean    # 100% schedulable dataset (10/10 scheduled, 0 warnings)
.\run.bat data/stress   # High-load multi-constraint stress dataset (15 sessions)
```

---

## Input Data Formats (`data/`)

| File | Format | Columns / Fields | Example |
| :--- | :--- | :--- | :--- |
| `courses.csv` | CSV (header on line 1) | `code,title,year,instructorId,theoryHours,labHours,students` | `SENG201,Object-Oriented Programming,2,I02,3,2,55` |
| `instructors.txt` | `\|`-delimited TXT (`#` comments) | `instructorId \| name \| unavailable periods \| preferred time` | `I05 \| Dr. Aksoy \| \| MORNING` |
| `rooms.csv` | CSV (header on line 1) | `roomId,type,capacity,unavailable periods` | `A102,CLASSROOM,40,Thu 09-11` |
| `constraints.txt` | `\|`-delimited TXT (`#` comments) | `requestType \| courseCode \| session (T,L,-) \| value \| priority` | `FIXED_TIME \| SENG301 \| T \| Wed 13-16 \| MANDATORY` |

- Required room type is derived from each session block (`THEORY -> CLASSROOM`, `LAB -> LABORATORY`).
- Faulty records (non-numeric values, wrong field counts, unknown IDs) are skipped with a warning showing the file name and line number; the program never crashes.

---

## Menu Guide

| Option | Description |
| :--- | :--- |
| **1. Load input data** | Reads and validates all four input files, creates `-T`/`-L` sessions, and displays any warnings (Screen 2). |
| **2. Generate timetable automatically** | Runs Step 1/2 (mandatory fixed-time requests) and Step 2/2 (greedy scheduling with `HC-01`–`HC-09` & `SC-01`–`SC-04`) and prints the report and summary (Screen 3). |
| **3. View timetable by year group** | Prints a 5-day × 8-slot weekly grid (`09:00–17:00`), session details, and unscheduled sessions for Year 1–4 (Screen 4). |
| **4. View all scheduled sessions** | Lists every scheduled session with title, year, instructor, day/time, and room. |
| **5. View unscheduled sessions and warnings** | Lists unscheduled sessions classified as `NO ROOM` or `CONSTRAINT`, plus all soft-constraint warnings (Screen 5). |
| **6. Modify / remove an assignment** | Moves a session using the shared `ConstraintChecker.checkHard()` (with retry on conflict and `(y/n)` confirmation on soft warnings) or removes its assignment (Screen 6). |
| **7. Generate classroom request email** | Lists `NO ROOM` sessions, suggests a free time for both year group and instructor, displays a formal email draft, and saves to `output/classroom_request_<CODE>.txt` (Screen 7). |
| **8. Save timetable to file** | Writes all year-group timetables, unscheduled sessions, and warnings to `output/timetable.txt` and exports all sessions to `output/timetable.csv`. |
| **0. Exit** | Exits cleanly. |

---

## Repository Structure

```text
.
├── data/
│   ├── courses.csv, instructors.txt, rooms.csv, constraints.txt   # Default assignment dataset
│   ├── clean/                                                     # Clean dataset (10/10 scheduled)
│   └── stress/                                                    # Stress dataset (15 sessions, HC/SC triggers)
├── docs/
│   ├── requirements/
│   │   ├── SRS-v2.md
│   │   └── SRS-final.md
│   ├── design/
│   │   ├── SDD-v2.md
│   │   ├── SDD-final.md                                           # Single source of truth: Mermaid UML class diagram & flowchart
│   │   └── algorithm-pseudocode.md
│   ├── testing/
│   │   └── Test-Results.md                                        # Real test runs for all 14 assignment scenarios
│   ├── algorithm-explanation.md                                   # Plain-language walkthrough + hand-traced example
│   ├── demo-script.md                                             # 5-minute video script & Week 13 live-demo checklist
│   ├── Checkpoint-1-Report.md
│   └── Checkpoint-2-Report.md
├── output/
│   ├── timetable.txt
│   ├── timetable.csv
│   ├── classroom_request_SENG101.txt
│   └── classroom_request_SENG201.txt
├── src/
│   ├── Main.java, ConsoleMenu.java, DataLoader.java
│   ├── Course.java, Instructor.java, Room.java, Session.java, TimeSlot.java, SpecialRequest.java
│   ├── Timetable.java, Scheduler.java, ConstraintChecker.java, ReportGenerator.java
│   └── SessionType.java, RoomType.java, RequestType.java, ProblemType.java
├── run.bat
├── run.sh
└── README.md
```

---

## Demo Video

- **Demo Video (Google Drive):** [Watch Demo Video](https://drive.google.com/drive/folders/1P3_aCm9dW-Vf9KXuSmr7_06l-kO__-4C)
- **Access Note:** Ensure Google Drive sharing permissions are set to **"Anyone with the link can view"** (*Bağlantıya sahip herkes görüntüleyebilir*) so the video can be played without requesting access.
