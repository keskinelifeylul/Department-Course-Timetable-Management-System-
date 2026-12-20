# Manual Test Results — Department Course Timetable Management System

## Cover

| Field | Value |
| :--- | :--- |
| **Project** | Department Course Timetable Management System |
| **Document** | Manual Test Results (`Test-Results`) |
| **Version** | Final (v4.0.0-rc1) |
| **Date** | 20.12.2026 |
| **Team** | Arda Güneş (`ardagunes1907`) · Elif Eylül Keskin (`keskinelifeylul`) |
| **Environment** | OpenJDK 21.0.12.1 (`javac -Xlint:all -encoding UTF-8 -d out src/*.java`, `java -cp out Main`) on Windows |
| **Datasets tested** | `data/` (default assignment dataset), `data/clean/` (fully schedulable dataset), `data/stress/` (high-load multi-constraint dataset), `nonexistent_dir` (missing-files test) |

---

## 1. Test Results Table (All 14 Assignment Scenarios + Additional Checks)

All actual results below were observed by executing the compiled Java application (`java -cp out Main`) against real datasets.

| Test ID | Related IDs | Test Scenario & Input | Expected Result | Actual Result (Observed) | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-01** | `FR-04`, `FR-13`, `FR-18`, `NFR-03` | **Successful automatic assignment:** Run Option `1` then Option `2` on `data/clean/` (6 courses, 10 sessions, sufficient rooms) and on `data/` (6 valid courses, 10 sessions). | Valid sessions are placed in consecutive slots with zero hard-constraint violations; `data/clean/` schedules 10/10 sessions with 0 warnings in < 5 s. | `data/clean/`: `SUMMARY: Total sessions: 10 \| Scheduled: 10 \| Unscheduled: 0 \| Warnings: 0` (completed in < 1 s). `data/`: 7/10 scheduled, 3 unscheduled (2 `NO ROOM`, 1 `CONSTRAINT`), 0 warnings. | **Pass** |
| **TC-02** | `HC-01`, `FR-05`, `FR-21` | **Instructor scheduling conflict:** In `data/`, Dr. Kaya already teaches `SENG101-T` (`Mon 09:00-12:00`). Attempt via Option `6` to move `SENG203-T` (also Dr. Kaya) to `Mon 09:00`, `A102`. | Move is rejected with `HC-01 Instructor conflict` naming Dr. Kaya and `SENG101-T`; original assignment (`Tue 09:00-12:00, A102`) is kept. | Output: `[X] HC-01 Instructor conflict: Dr. Kaya already teaches SENG101-T on Mon 09:00-12:00` (plus `HC-02` for `A102`) and `Modification REJECTED. The current assignment is kept.` | **Pass** |
| **TC-03** | `HC-02`, `FR-05`, `FR-21` | **Classroom scheduling conflict:** In `data/`, `B202` is used by `SENG401-L` (`Mon 11:00-13:00`). Attempt via Option `6` to move `SENG203-L` to `Mon 11:00`, `B202`. | Move is rejected with `HC-02 Room conflict` naming `B202` and `SENG401-L`; prompt asks `Try another option? (y/n)`. | Output: `[X] HC-02 Room conflict: B202 is used by SENG401-L on Mon 11:00-13:00` (alongside `HC-01`/`HC-03` on that slot), `Modification REJECTED. The current assignment is kept.`, followed by `Try another option? (y/n):`. | **Pass** |
| **TC-04** | `HC-03`, `FR-05`, `FR-21` | **Year-group scheduling conflict:** In `data/`, Year 2 already has `SENG201-T` (`Mon 12:00-15:00`). Attempt via Option `6` to move `SENG203-T` (Year 2) to `Mon 13:00`, `A101`. | Move is rejected with `HC-03 Year-group conflict` naming Year 2 and `SENG201-T`; original assignment is kept. | Output: `[X] HC-03 Year-group conflict: Year 2 already has SENG201-T on Mon 12:00-15:00` (plus `HC-01`/`HC-02`), `Modification REJECTED. The current assignment is kept.` | **Pass** |
| **TC-05** | `HC-05`, `FR-16`, `FR-20` | **Insufficient classroom/lab capacity:** In `data/`, `SENG101-L` (70 students) and `SENG201-L` (55 students) require a Laboratory, while largest lab `B202` holds 50. | Both sessions are detected early by `hasSuitableRoom()`, left unscheduled, and marked `NO ROOM` with `HC-05` reason. | Generation log: `[FAIL] SENG101-L HC-05: no laboratory with capacity >= 70` and `[FAIL] SENG201-L HC-05: no laboratory with capacity >= 55`. Listed as `NO ROOM` in Option `5`. | **Pass** |
| **TC-06** | `HC-07`, `FR-03`, `FR-05` | **Unavailable instructor:** In `data/`, Dr. Demir is unavailable `Mon 09-12` (and `Fri` via `UNAVAILABLE_DAY`), and Dr. Sahin is unavailable `Fri`. | `SENG201-T` skips `Mon 09-12` and is placed at `Mon 12:00-15:00`; `SENG305-T` (fixed `Fri 09-12`) is rejected with `HC-07`. | `SENG201-T -> Mon 12:00-15:00, Room A101 (after 3 rejected attempts)`; `SENG305-T` failed with `HC-07 Instructor availability: Dr. Sahin is unavailable on Friday`. | **Pass** |
| **TC-07** | `HC-08`, `FR-14` | **Fixed-time course requirement:** `SENG301-T` fixed `Wed 13-16` (`MANDATORY`); `SENG305-T` fixed `Fri 09-12` (`MANDATORY`, conflicting with `HC-07`). | `SENG301-T` is processed first and placed at `Wed 13:00-16:00` in `A101` (cap 80 >= 45); `SENG305-T` is NOT moved and is reported as `CONSTRAINT`. | Step 1/2: `[OK] SENG301-T -> Wed 13:00-16:00, Room A101 (fixed by request)`; `[FAIL] SENG305-T Fixed time Fri 09:00-12:00 violates HC-07 Instructor availability: Dr. Sahin is unavailable on Friday`. | **Pass** |
| **TC-08** | `SC-01`, `FR-10`, `FR-17` | **Laboratory scheduling preference (`SC-01` — day & time comparison, fallback warning, and `LAB_BEFORE_THEORY` exception):** *(Run 1 — data-file error found, not a code bug):* `data/constraints.txt` contained an unintended `LAB_BEFORE_THEORY` exemption for `SENG203`, so `SENG203-L` was placed `Mon 15:00-17:00` before `SENG203-T` (`Tue 09:00-12:00`) with 0 warnings. *(Data fix):* Removed the erroneous `LAB_BEFORE_THEORY` line for `SENG203`. *(Run 2a — default `data/`):* Verify `SENG203-L` prefers a slot after `SENG203-T` (later day or same day `startHour >= theory.endHour`). *(Run 2b — fallback & exception test):* Fix `SENG302-T` (with `LAB_BEFORE_THEORY`) and `SENG203-T` (without exemption) to `Tue 09-12` with post-theory lab slots blocked so both labs must be placed `Mon 09-11`. | (2a) `SENG203-L` is placed after `SENG203-T` (`Tue 12:00-14:00, B202`) with 0 warnings; (2b) Exempted `SENG302-L` is placed before theory with **no** `SC-01` warning, while non-exempt `SENG203-L` is accepted with `[WARN] SC-01`. | *(Run 1 — data-file error):* **Fail** (`SENG203-L` placed `Mon 15:00` before `Tue 09:00` with 0 warnings due to unintended `LAB_BEFORE_THEORY` line in `data/constraints.txt`, not a code defect). *(Run 2a after data fix):* `SENG203-T -> Tue 09:00-12:00, A102`; `SENG203-L -> Tue 12:00-14:00, B202` (0 warnings). *(Run 2b fallback + exception):* `SENG203-L -> Mon 09:00-11:00, B202 (after 25 rejected attempts)` + `[WARN] SC-01 SENG203-L is placed before SENG203-T`; `SENG302-L -> Mon 09:00-11:00, B201` with **0 warnings** (`Warnings: 1` total). | **Fail (data error) → Fixed → Pass** |
| **TC-09** | `FR-15`, `FR-18` | **Successful selection of an alternative room or time slot:** In `data/`, `SENG203-T` cannot use Monday morning/afternoon due to Dr. Kaya (`HC-01`) and Year 2 (`HC-03`) conflicts. | Scheduler rejects conflicting attempts, counts them, and selects an alternative valid slot (`Tue 09:00-12:00`) and smallest suitable room (`A102`, cap 40 >= 38). | Output: `[OK] SENG203-T -> Tue 09:00-12:00, Room A102 (after 12 rejected attempts)`. | **Pass** |
| **TC-10** | `FR-16`, `FR-20` | **Unscheduled course session reporting (Screen 5):** Run Option `5` on `data/`. | Displays unscheduled sessions separated by `NO ROOM` (`SENG101-L`, `SENG201-L`) and `CONSTRAINT` (`SENG305-T`) with student counts, hours, and HC reasons, plus guidance notes and soft warnings. | Option `5` printed all 3 unscheduled sessions with exact columns (`#`, `Session`, `Year`, `Hours`, `Students`, `Problem type`, `Reason`), guidance for option 7 vs coordinator action, and `=== SOFT-CONSTRAINT WARNINGS ===`. | **Pass** |
| **TC-11** | `FR-07`, `FR-24`, `FR-26` | **Classroom request email generation (Screen 7):** Run Option `7` on `data/`, select `1` (`SENG101-L`) and `2` (`SENG201-L`), confirm saving (`y`). | Lists only `NO ROOM` sessions (`SENG101-L`, `SENG201-L`), suggests a slot free for both year group and instructor, displays formal email draft, and writes `output/classroom_request_SENG101.txt` & `output/classroom_request_SENG201.txt`. | Suggested `Monday 12:00-14:00` for `SENG101-L` and `Tuesday 12:00-14:00` for `SENG201-L`; printed formal drafts and saved both files to `output/`. | **Pass** |
| **TC-12** | `FR-02`, `FR-11`, `FR-12`, `NFR-01`, `NFR-05` | **Invalid input data & missing files:** (a) Load `data/` containing `"three"` on `courses.csv` line 8 and unknown course `SENG499` on `constraints.txt` line 7; (b) Run with `nonexistent_dir`. | Faulty lines are skipped with file name + line number warnings without crashing; missing files print `NOT FOUND` warnings and Option `2` refuses generation gracefully. | (a) Printed `courses.csv, line 8: invalid value "three" for theory hours -> record skipped` and `constraints.txt, line 7: course "SENG499" not found -> request ignored` (6 courses, 10 sessions loaded). (b) Printed 4 `not found` warnings and refused Option `2` cleanly. | **Pass** |
| **TC-13** | `FR-21`, `FR-22`, `FR-23`, `SC-01`, `SC-02`, `SC-03` | **Manual timetable modification & removal (Screen 6):** (a) Reject invalid move and retry via `Try another option? (y/n): y` to valid slot `Wed 10:00, A102`; (b) Move `SENG401-T` to `Mon 14:00, A102` (soft warnings `SC-01`, `SC-02`, `SC-03`) and confirm `y`; (c) Remove `SENG401-T` (action `2`). | Valid retry updates assignment; soft-warning move prompts `Apply the change anyway? (y/n)` and updates Screen 5 warnings; removal moves `SENG401-T` to unscheduled list and clears its warnings. | (a) `Assignment updated: SENG203-T -> Wed 10:00-13:00, A102`. (b) Showed `[!] SC-01`, `[!] SC-02`, `[!] SC-03`, confirmed `y`, and warnings appeared in Option `5`. (c) `[OK] Assignment removed. SENG401-T is now listed as unscheduled.` and listed in Option `5`. | **Pass** |
| **TC-14** | `FR-04`, `HC-01`–`HC-09`, `SC-01`–`SC-03` | **Timetable generation with multiple simultaneous constraints:** Run Option `1`, `2`, `5` on `data/stress/` (10 courses, 15 sessions, tight rooms, unavailable room hours `A101 Mon 09-10`, `B202 Mon 09-12`, unavailable instructor days, morning/afternoon preferences, fixed times, mandatory & preferred specific rooms). | All hard constraints hold for every placed session; `A101` Mon 09-10 avoided (`HC-09`); Dr. Aksoy's overflow sessions placed with `[WARN] SC-02`; `SENG401-L` (`SPECIFIC_ROOM B202`) fails cleanly when `B202` is unavailable in Dr. Aksoy's only free day. | `SUMMARY: Total sessions: 15 \| Scheduled: 11 \| Unscheduled: 4 \| Warnings: 2`. `SENG101-T` shifted to `Mon 10:00-13:00` (avoiding `A101` `Mon 09-10`); `SENG401-T` & `SENG405-T` recorded `[WARN] SC-02`; `SENG401-L` marked `CONSTRAINT` (`SPECIFIC_ROOM B202`). | **Pass** |

### Additional Verification Checks

| Test ID | Related IDs | Scenario | Expected Result | Actual Result (Observed) | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-15** | `HC-04` | Move `SENG203-T` (3 h) to `Mon 15:00` (ends `18:00 > 17:00`) via Option `6`. | Rejected with `HC-04 Working hours`. | `[X] HC-04 Working hours: SENG203-T (3 h) cannot start at 15:00; sessions must be Mon-Fri 09:00-17:00`. | **Pass** |
| **TC-16** | `HC-09` | Move `SENG203-T` to `Thu 09:00`, `A102` (unavailable `Thu 09-11`) via Option `6`. | Rejected with `HC-09 Room availability`. | `[X] HC-09 Room availability: A102 is unavailable on Thu 09:00-11:00`. | **Pass** |
| **TC-17** | `HC-08` | Move `SENG401-L` (mandatory `SPECIFIC_ROOM B202`) to `B201` via Option `6`. | Rejected with `HC-08 Specific room`. | `[X] HC-08 Specific room: SENG401-L must use room B202`. | **Pass** |
| **TC-18** | `NFR-02`, `NFR-01` | Enter `"abc"` and `"99"` at main menu prompt. | Displays invalid choice message and redisplays menu without crashing. | `Invalid choice "abc". Please enter a number from 0 to 8.` and `Invalid choice "99". Please enter a number from 0 to 8.` | **Pass** |
| **TC-19** | `FR-06`, `FR-08`, `FR-19` | Run Option `3` (Year 2), Option `4`, and Option `8` on `data/`. | Displays 5×8 grid, all scheduled list, and saves `output/timetable.txt` & `output/timetable.csv`. | Printed Year 2 grid + details, 7-row scheduled table, and saved both `output/timetable.txt` and `output/timetable.csv`. | **Pass** |

---

## 2. Sample Captured Output (Real Execution)

### 2.1 Default Dataset (`data/`) — Options 1, 2, 5, 7, 8

```text
=== LOAD INPUT DATA ===
Reading data/courses.csv .... 6 courses loaded
Reading data/instructors.txt .... 5 instructors loaded
Reading data/rooms.csv .... 4 rooms loaded
Reading data/constraints.txt .... 5 requests loaded (4 mandatory, 1 preferred)

WARNINGS:
  courses.csv, line 8: invalid value "three" for theory hours -> record skipped
  constraints.txt, line 7: course "SENG499" not found -> request ignored

Data loaded with 2 warning(s). 10 session(s) created.

=== AUTOMATIC TIMETABLE GENERATION ===
Step 1/2: Processing fixed-time requests...
  [OK]   SENG301-T  -> Wed 13:00-16:00, Room A101 (fixed by request)
  [FAIL] SENG305-T  Fixed time Fri 09:00-12:00 violates HC-07 Instructor availability: Dr. Sahin is unavailable on Friday
Step 2/2: Scheduling remaining sessions...
  [OK]   SENG101-T  -> Mon 09:00-12:00, Room A101
  [FAIL] SENG101-L  HC-05: no laboratory with capacity >= 70
  [OK]   SENG201-T  -> Mon 12:00-15:00, Room A101 (after 3 rejected attempts)
  [FAIL] SENG201-L  HC-05: no laboratory with capacity >= 55
  [OK]   SENG203-T  -> Tue 09:00-12:00, Room A102 (after 12 rejected attempts)
  [OK]   SENG203-L  -> Tue 12:00-14:00, Room B202
  [OK]   SENG401-T  -> Mon 09:00-11:00, Room A102
  [OK]   SENG401-L  -> Mon 11:00-13:00, Room B202 (special request: must use B202)
--------------------------------------------------
SUMMARY: Total sessions: 10 | Scheduled: 7 | Unscheduled: 3 | Warnings: 0
--------------------------------------------------
```

### 2.1b SC-01 Automatic Fallback Warning & `LAB_BEFORE_THEORY` Exception (`TC-08`, Run 2b)

```text
=== AUTOMATIC TIMETABLE GENERATION ===
Step 1/2: Processing fixed-time requests...
  [OK]   SENG302-T  -> Tue 09:00-12:00, Room A102 (fixed by request)
  [OK]   SENG203-T  -> Tue 09:00-12:00, Room A101 (fixed by request)
Step 2/2: Scheduling remaining sessions...
  [OK]   SENG203-L  -> Mon 09:00-11:00, Room B202 (after 25 rejected attempts)
  [WARN] SENG203-L  SC-01 SENG203-L is placed before SENG203-T (Mon 09:00-11:00 < Tue 09:00-12:00)
  [OK]   SENG302-L  -> Mon 09:00-11:00, Room B201
--------------------------------------------------
SUMMARY: Total sessions: 4 | Scheduled: 4 | Unscheduled: 0 | Warnings: 1
--------------------------------------------------
```

### 2.2 Manual Modification — Conflict Rejection, Retry & Soft Warning (`TC-02`, `TC-03`, `TC-13`, `TC-15`, `TC-16`)

```text
Selected: SENG203-T - Data Structures (3 h, 38 students, Instructor: Dr. Kaya)
Current assignment: Tue 09:00-12:00, Room A102
...
Checking hard constraints...
  [X] HC-01 Instructor conflict: Dr. Kaya already teaches SENG101-T on Mon 09:00-12:00
  [X] HC-02 Room conflict: A102 is used by SENG401-T on Mon 09:00-11:00
Modification REJECTED. The current assignment is kept.
Try another option? (y/n): y
...
Checking hard constraints...
  [OK] All hard constraints satisfied.
Assignment updated: SENG203-T -> Wed 10:00-13:00, A102

Selected: SENG401-T - Software Project Management (2 h, 30 students, Instructor: Dr. Aksoy)
Current assignment: Mon 09:00-11:00, Room A102
...
Checking hard constraints...
  [OK] All hard constraints satisfied.
  [!] SC-01 SENG401-L is placed before SENG401-T (Mon 11:00-13:00 < Mon 14:00-16:00)
  [!] SC-02 SENG401-T: Dr. Aksoy prefers morning hours; placed at Mon 14:00-16:00
  [!] SC-03 Year 4 will have a 1-hour gap on Monday (13:00-14:00)
Apply the change anyway? (y/n): y
Assignment updated: SENG401-T -> Mon 14:00-16:00, A102
```

### 2.3 Stress Dataset (`data/stress/`) — Multiple Simultaneous Constraints (`TC-14`)

```text
=== AUTOMATIC TIMETABLE GENERATION ===
Step 1/2: Processing fixed-time requests...
  [OK]   SENG301-T  -> Wed 13:00-16:00, Room A101 (fixed by request)
  [FAIL] SENG305-T  Fixed time Fri 09:00-12:00 violates HC-07 Instructor availability: Dr. Sahin is unavailable on Friday
Step 2/2: Scheduling remaining sessions...
  [OK]   SENG101-T  -> Mon 10:00-13:00, Room A101 (after 1 rejected attempt)
  [FAIL] SENG101-L  HC-05: no laboratory with capacity >= 70
  [OK]   SENG201-T  -> Mon 13:00-16:00, Room A101 (after 4 rejected attempts)
  [FAIL] SENG201-L  HC-05: no laboratory with capacity >= 55
  [OK]   SENG103-T  -> Tue 09:00-12:00, Room A101 (after 6 rejected attempts)
  [OK]   SENG203-T  -> Tue 09:00-12:00, Room A102 (after 12 rejected attempts)
  [OK]   SENG203-L  -> Tue 12:00-14:00, Room B202 (after 10 rejected attempts)
  [OK]   SENG307-T  -> Tue 13:00-16:00, Room A102 (after 4 rejected attempts)
  [OK]   SENG307-L  -> Thu 13:00-15:00, Room B202 (after 3 rejected attempts)
  [OK]   SENG403-T  -> Mon 09:00-12:00, Room A102
  [OK]   SENG401-T  -> Mon 12:00-14:00, Room A102 (after 30 rejected attempts)
  [WARN] SENG401-T  SC-02 SENG401-T: Dr. Aksoy prefers morning hours; placed at Mon 12:00-14:00
  [OK]   SENG405-T  -> Mon 14:00-16:00, Room A102 (after 34 rejected attempts)
  [WARN] SENG405-T  SC-02 SENG405-T: Dr. Aksoy prefers morning hours; placed at Mon 14:00-16:00
  [FAIL] SENG401-L  SPECIFIC_ROOM B202: room busy or unavailable in all free slots
--------------------------------------------------
SUMMARY: Total sessions: 15 | Scheduled: 11 | Unscheduled: 4 | Warnings: 2
--------------------------------------------------
```

---

## 3. Known Limitations & Unresolved Issues

1. **Greedy algorithm without backtracking:** Once a session is placed, the scheduler never moves it to make room for a later session. On heavily constrained datasets, a session may remain unscheduled even if a different ordering could place it. The coordinator can adjust assignments manually via Option `6`.
2. **Soft constraints are not globally optimized:** Preferred slots are tried first (`Tier 0`–`Tier 3`), but the scheduler does not compare multiple complete timetables or score gap lengths (`SC-03`).
3. **Mandatory fixed-time conflicts require coordinator intervention:** If a `MANDATORY` `FIXED_TIME` request violates another hard constraint (such as `SENG305-T` vs. `HC-07`), the system deliberately refuses to relocate it and reports it as `CONSTRAINT`.
4. **Console-only interface and text-only email drafts:** Per SRS §1.2 Out of Scope, no GUI, database, or automatic SMTP email sending is implemented.

---

## AI-Use Declaration

| Tool | Used for | How we checked the result |
| :--- | :--- | :--- |
| **Antigravity AI assistant** | Helping structure scripted test runs and format `Test-Results.md` from actual execution logs | Every test scenario was executed against the compiled Java program (`java -cp out Main`), and every actual result in Section 1 and Section 2 was verified directly from real terminal output. |
