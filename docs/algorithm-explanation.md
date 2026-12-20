# Plain-Language Algorithm Explanation & Hand-Traced Example

This guide explains how our automatic timetable scheduler (`Scheduler.java` + `ConstraintChecker.java`) works in plain language, so either team member can explain every step clearly during the Week 13 live demo.

---

## 1. Big-Picture Idea

Each course in `courses.csv` is split by `Course.createSessions()` into at most two **unbreakable blocks**:
- a **theory block** (`-T`, needs a `CLASSROOM`), and/or
- a **laboratory block** (`-L`, needs a `LABORATORY`).

Because each block is placed whole in consecutive hours on one day (`Mon–Fri`, `09:00–17:00`), soft constraint **`SC-04` (consecutive teaching hours)** is always satisfied automatically.

Our algorithm is a **simple two-step greedy rule-based scheduler** (no backtracking, no numerical scoring):
1. **Step 1/2 — Fixed-time requests first:** Mandatory `FIXED_TIME` sessions have only one allowed slot, so we place them before anything else can block their slot. If a mandatory fixed time violates another hard constraint, we **never move it**; we report it as `CONSTRAINT`.
2. **Step 2/2 — Remaining sessions in priority order:** We sort the remaining sessions from hardest to easiest to place, then for each session we scan candidate slots (preferred slots first) and suitable rooms (smallest fitting room first), placing the session at the **first combination that satisfies all 9 hard constraints**.

---

## 2. Answering the Six Checkpoint Questions

1. **In what order are sessions processed?**
   - Mandatory `FIXED_TIME` sessions first (`scheduleFixedSessions()`).
   - Remaining sessions (`sortSessions()`): **largest student count first** (big classes have fewer fitting rooms), **theory before lab** for the same course (so the lab knows when its theory ended for `SC-01`), then **longer duration first** (3-hour blocks are harder to fit than 2-hour blocks).
2. **How are time slots chosen?**
   - `buildCandidateSlots()` scans Monday–Friday, `09:00` up to `17:00 - hours`, and puts slots into four tiers:
     - **Tier 0:** Any `PREFERRED` fixed time.
     - **Tier 1:** Slots matching the instructor's `MORNING`/`AFTERNOON` preference (`SC-02`), avoiding preferred unavailable days, AND (for labs without `LAB_BEFORE_THEORY`) starting at or after the theory block (`SC-01`).
     - **Tier 2:** Slots satisfying lab-after-theory and preferred day (even if morning/afternoon is missed).
     - **Tier 3:** All remaining working-hour slots.
3. **How are rooms chosen?**
   - If the session has a mandatory `SPECIFIC_ROOM` request (e.g., `SENG401-L` → `B202`), **only that room** is tried.
   - Otherwise, `getSuitableRoomsSorted()` keeps only rooms matching the required `RoomType` and `capacity >= students`, sorted **smallest capacity first** so big rooms like `A101` (80 seats) are saved for big courses.
4. **How are constraints checked?**
   - Both automatic scheduling and manual editing (Option `6`) call the exact same **`ConstraintChecker.checkHard(session, slot, room)`** method:
     - `checkSlot()` checks `HC-04` (working hours), `HC-01` (instructor conflict), `HC-03` (year-group conflict), `HC-07` (instructor availability), and `HC-08` (fixed time).
     - `checkRoom()` checks `HC-06` (room type), `HC-05` (capacity), `HC-02` (room conflict), `HC-09` (room availability), and `HC-08` (specific room).
   - Once a valid `(slot, room)` is found, `checkSoft()` checks `SC-01`, `SC-02`, and `SC-03` and logs any warnings without rejecting the placement.
5. **How are conflicts handled?**
   - If a room fails `checkHard()`, we increment the rejected-attempt counter and try the next suitable room at that same slot. If no room works at that slot, we move to the next candidate slot in tier order. Already placed sessions are never moved.
6. **When is a session declared unschedulable?**
   - **Early exit (`NO ROOM`):** Before trying any of the 40 weekly slots, `hasSuitableRoom()` checks whether *any* room of the right type and capacity exists. If not (e.g., `SENG101-L` with 70 students vs. largest lab 50), it immediately marks `NO ROOM`.
   - **After fixed-time check or full search:** If every failure was only room occupancy/unavailability (`HC-02`/`HC-09`), it is marked `NO ROOM`; otherwise it is marked `CONSTRAINT` with the specific violated rule.

---

## 3. Hand-Traced Example on the Default Dataset (`data/`)

**Rooms:** `A101` (Classroom, 80), `A102` (Classroom, 40, unavail Thu 09–11), `B201` (Lab, 30), `B202` (Lab, 50).

| Step | Session | Students / Hours | What the scheduler checks | Final Result |
| :--- | :--- | :--- | :--- | :--- |
| **1 (Fixed)** | `SENG301-T` (Year 3, Dr. Yildiz) | 45 / 3h | Fixed `Wed 13–16`. Only `A101` (80 >= 45) fits `HC-05`. All HCs pass. | **[OK]** `Wed 13:00-16:00, A101` |
| **2 (Fixed)** | `SENG305-T` (Year 3, Dr. Sahin) | 40 / 3h | Fixed `Fri 09–12`. Dr. Sahin is unavailable Friday (`HC-07`). Mandatory fixed time is never moved. | **[FAIL] CONSTRAINT** (`HC-07`) |
| **3** | `SENG101-T` (Year 1, Dr. Kaya) | 70 / 3h | Largest remaining class. Only `A101` fits. First slot `Mon 09–12` is free. | **[OK]** `Mon 09:00-12:00, A101` |
| **4** | `SENG101-L` (Year 1, Dr. Kaya) | 70 / 2h | `hasSuitableRoom()` sees largest lab `B202` holds 50 < 70. Exits immediately. | **[FAIL] NO ROOM** (`HC-05`) |
| **5** | `SENG201-T` (Year 2, Dr. Demir) | 55 / 3h | Only `A101` fits. `Mon 09–12`, `10–13`, `11–14` fail (`HC-07` Dr. Demir unavail `Mon 09-12` + `A101` busy). `Mon 12–15` passes! | **[OK]** `Mon 12:00-15:00, A101` (3 rejected) |
| **6** | `SENG201-L` (Year 2, Dr. Demir) | 55 / 2h | `hasSuitableRoom()` sees max lab 50 < 55. Exits immediately. | **[FAIL] NO ROOM** (`HC-05`) |
| **7** | `SENG203-T` (Year 2, Dr. Kaya) | 38 / 3h | Rooms `A102` (40), `A101` (80). All Monday slots fail (`HC-01` Dr. Kaya busy 09–12; `HC-03` Year 2 busy 12–15). `Tue 09–12` in `A102` passes! | **[OK]** `Tue 09:00-12:00, A102` (12 rejected) |
| **8** | `SENG203-L` (Year 2, Dr. Kaya) | 38 / 2h | Has `LAB_BEFORE_THEORY` (no `SC-01` penalty). Only `B202` (50) fits. `Mon 09–15` fail (`HC-01`/`HC-03`). `Mon 15–17` in `B202` passes with 0 gap! | **[OK]** `Mon 15:00-17:00, B202` (6 rejected) |
| **9** | `SENG401-T` (Year 4, Dr. Aksoy) | 30 / 2h | Dr. Aksoy prefers `MORNING` (Tier 1). `Mon 09–11` in smallest fitting classroom `A102` passes! | **[OK]** `Mon 09:00-11:00, A102` |
| **10** | `SENG401-L` (Year 4, Dr. Aksoy) | 30 / 2h | Mandatory `SPECIFIC_ROOM B202`. Tier 1 tries `MORNING` slots after `SENG401-T` (`Mon 09–11`): `Mon 11–13` ends at `13:00` (still morning!) and passes! | **[OK]** `Mon 11:00-13:00, B202` |

**Result:** **7 scheduled, 3 unscheduled (2 `NO ROOM`, 1 `CONSTRAINT`), 0 warnings.** Every scheduled session satisfies all 9 hard constraints (unlike the illustrative PDF screens, which accidentally double-booked Dr. Kaya on Monday 09:00 and put 45 students into 40-seat `A102`).

---

## 4. Limitations to Mention at the Demo

- Because the algorithm is **greedy (no backtracking)**, failing to schedule a session does **not** mathematically prove that no valid timetable exists — moving an earlier session might open space.
- Soft constraints guide the search order locally rather than globally optimizing across all possible timetables.
- Coordinators can always refine the generated timetable using **Option 6 (Manual Modification)**, which enforces the exact same hard constraints.
