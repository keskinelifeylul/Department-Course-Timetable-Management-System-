# Demo Video Script & Week 13 Live-Demo Checklist

Prepared for **SENG 271 Week 13 / Checkpoint 3** (Live Demo: **24 December 2026** · Video & Final Report: **27 December 2026**).

---

## 1. Five-Minute Demo Video Script (Maximum 5:00)

Start from the repository root with a clean terminal window and large font (`run.bat` on Windows or `./run.sh` on macOS/Linux).

### 0:00 – 0:45 | Launch & Load Input Files (Screen 1 & Screen 2)
- **Command:** `run.bat` (or `./run.sh`)
- **Inputs:** `1`, then press `Enter`.
- **What to say:**
  - Introduce both team members and the project (Department Course Timetable Management System, pure Java, zero external libraries).
  - Point out that `DataLoader` reads two formats (`.csv` for courses/rooms, `|`-separated `.txt` for instructors/constraints).
  - Highlight the two deliberate faulty lines caught cleanly without crashing: `courses.csv, line 8` (`"three"`) and `constraints.txt, line 7` (`SENG499` not found).

### 0:45 – 1:50 | Automatic Generation & Year-Group Timetable (Screen 3 & Screen 4)
- **Inputs:** `2`, then press `Enter`; then `3`, `2`, then press `Enter`.
- **What to say:**
  - Explain **Step 1/2 (Fixed-time requests first):** `SENG301-T` is placed at `Wed 13:00-16:00` in `A101` (cap 80 >= 45 students, respecting `HC-05`). `SENG305-T` is **not moved** and fails with `HC-07` because Dr. Sahin is unavailable on Friday.
  - Explain **Step 2/2 (Remaining sessions):** sorted by students descending, theory before lab, hours descending; smallest sufficient room picked first. Point out `(after N rejected attempts)` showing alternative search when conflicts occur.
  - Explain **why `SENG201-T` (`Mon 12:00-15:00, A101`) is valid:** Dr. Demir is unavailable `Mon 09-12` (`HC-07`), `A101` is free at `12:00` (`HC-02`), capacity `80 >= 55` (`HC-05`), `CLASSROOM` matches theory (`HC-06`), Year 2 has no overlap (`HC-03`), and `12:00–15:00` is within `09:00–17:00` (`HC-04`).
  - Show Year 2's 5×8 weekly grid (`Option 3 -> 2`) and point out `SENG201-L` listed below as unscheduled.

### 1:50 – 3:15 | Conflict Handling: Booked Room Rejection → Valid Alternative (Screen 6)
This exact command sequence demonstrates a **pure `HC-02` room conflict**, rejection, retry, valid update, and the updated Year 2 timetable:

| Step | Prompt on screen | Exact input to type | Expected output |
| :--- | :--- | :--- | :--- |
| 1 | `Select an option:` | `6` | Opens `=== MODIFY / REMOVE AN ASSIGNMENT ===` |
| 2 | `Enter session name (e.g. SENG201-T) or 0 to cancel:` | `SENG201-T` | Shows current assignment `Mon 12:00-15:00, Room A101` |
| 3 | `Select an action:` | `1` | Lists available rooms |
| 4 | `Enter new day (Mon, Tue, Wed, Thu, Fri):` | `Wed` | — |
| 5 | `Enter start hour (9-16):` | `13` | — |
| 6 | `Enter room ID:` | `A101` | `[X] HC-02 Room conflict: A101 is used by SENG301-T on Wed 13:00-16:00` → `Modification REJECTED. The current assignment is kept.` |
| 7 | `Try another option? (y/n):` | `y` | Re-prompts for day/hour/room |
| 8 | `Enter new day (Mon, Tue, Wed, Thu, Fri):` | `Tue` | — |
| 9 | `Enter start hour (9-16):` | `14` | — |
| 10 | `Enter room ID:` | `A101` | `[OK] All hard constraints satisfied.` → `Assignment updated: SENG201-T -> Tue 14:00-17:00, A101` |
| 11 | `Press Enter to return to the main menu...` | *(Enter)* | Returns to menu |
| 12 | `Select an option:` | `3` | Prompts for year group |
| 13 | `Enter year group (1-4):` | `2` | Displays updated Year 2 weekly grid with `SENG201-T A101` now on **Tuesday 14:00–17:00** |

- **What to say:** Emphasize that Option `6` calls the **exact same** `ConstraintChecker.checkHard()` method used by the automatic scheduler.

### 3:15 – 4:30 | Room Shortage, Unscheduled List & Classroom Request Email (Screen 5 & Screen 7)
- **Inputs:** `5`, *(Enter)*; then `7`, `2`, `y`, *(Enter)*; then `8`, *(Enter)*; then `0`.
- **What to say:**
  - In Option `5`, point out the separation between `NO ROOM` (`SENG101-L`, `SENG201-L`) and `CONSTRAINT` (`SENG305-T`). Only `NO ROOM` sessions qualify for a classroom request.
  - In Option `7`, select `2` (`SENG201-L`, 55 students, Laboratory). Show the automatically suggested time — **`Wednesday 09:00-11:00`** (dynamically updated after moving `SENG201-T` to `Tue 14:00-17:00` so the lab still follows its theory under `SC-01`; before the move it is `Monday 15:00-17:00`) — the formal email draft to the Student Affairs Office, and confirm `y` to save `output/classroom_request_SENG201.txt` (no email is sent).
  - Run Option `8` to save `output/timetable.txt` and `output/timetable.csv`, then Option `0` to exit cleanly.

### 4:30 – 5:00 | Quick Wrap-Up (Optional Clean Run)
- Optionally run `run.bat data/clean` → `1`, `2`, `0` to show a **10/10 scheduled, 0 unscheduled, 0 warnings** run in 15 seconds, and briefly mention the greedy limitation (no backtracking).

---

## 2. Thursday Live-Demo Checklist (24 December 2026)

Check every box before entering class:

- [ ] **Both team members present** and able to explain any class, requirement, commit, test case, or algorithm step.
- [ ] **Clean compile works:** `javac -encoding UTF-8 -d out src/*.java` produces zero errors and zero warnings.
- [ ] **Default dataset (`data/`) ready:** demonstrates faulty-line warnings (`courses.csv` line 8, `constraints.txt` line 7), fixed time (`SENG301-T`), fixed-time conflict (`SENG305-T` / `HC-07`), mandatory specific room (`SENG401-L` / `B202`), room shortages (`SENG101-L`, `SENG201-L` / `HC-05`), and alternative slot search.
- [ ] **Clean dataset (`data/clean/`) ready:** `run.bat data/clean` schedules 10/10 sessions with 0 warnings.
- [ ] **Stress dataset (`data/stress/`) ready:** `run.bat data/stress` demonstrates `HC-09` room unavailability, `SC-02` morning-preference warnings, and `SPECIFIC_ROOM` unavailability.
- [ ] **All Section 8.3 features rehearsed live:**
  - [ ] Load files & invalid input handling (Option `1`)
  - [ ] Automatic generation with hard & soft constraints (Option `2`)
  - [ ] Weekly timetable by year group (Option `3`) and all scheduled sessions (Option `4`)
  - [ ] Unscheduled list (`NO ROOM` vs `CONSTRAINT`) and warnings (Option `5`)
  - [ ] Manual modification: booked-room rejection (`HC-02`), valid alternative retry, soft-warning `(y/n)` confirmation, and removal (Option `6`)
  - [ ] Classroom request email generation & file save (Option `7`)
  - [ ] Save timetable to `output/timetable.txt` & `output/timetable.csv` (Option `8`)
- [ ] **Documents & GitHub ready (by 27 December 2026):**
  - [ ] Instructor has repository access with full commit history (`V1 → V2 → V3 → v4.0.0`).
  - [ ] `docs/requirements/SRS-final.md`, `docs/design/SDD-final.md`, `docs/testing/Test-Results.md`, `output/` sample files, and `README.md` committed.
  - [ ] Demo video file or public direct-view link added to `README.md` (verified playable without requesting access).
