import java.util.ArrayList;

public class ConstraintChecker {
    private static final String[] FULL_DAY_NAMES = {
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"
    };

    private Timetable timetable;
    private ArrayList<SpecialRequest> requests;

    public ConstraintChecker(Timetable timetable, ArrayList<SpecialRequest> requests) {
        this.timetable = timetable;
        this.requests = requests;
    }

    /**
     * THE shared hard-constraint check (HC-01 .. HC-09).
     * Used by the automatic Scheduler AND by manual modification (menu option 6),
     * so both paths always apply exactly the same rules.
     * Returns an empty list when the placement is valid.
     */
    public ArrayList<String> checkHard(Session s, TimeSlot slot, Room r) {
        ArrayList<String> violations = new ArrayList<>();
        if (s == null || slot == null || r == null) {
            return violations;
        }
        violations.addAll(checkSlot(s, slot));
        violations.addAll(checkRoom(s, slot, r));
        return violations;
    }

    /**
     * Time-related hard constraints. They depend only on the time slot, not on the room:
     * HC-04 working hours, HC-01 instructor conflict, HC-03 year-group conflict,
     * HC-07 instructor availability, HC-08 mandatory fixed time.
     */
    public ArrayList<String> checkSlot(Session s, TimeSlot slot) {
        ArrayList<String> violations = new ArrayList<>();
        if (s == null || slot == null) {
            return violations;
        }
        addIfViolation(violations, checkWorkingHours(s, slot));
        addIfViolation(violations, checkInstructorConflict(s, slot));
        addIfViolation(violations, checkYearGroupConflict(s, slot));
        addIfViolation(violations, checkInstructorAvailability(s, slot));
        addIfViolation(violations, checkFixedTime(s, slot));
        return violations;
    }

    /**
     * Room-related hard constraints for one room at one time slot:
     * HC-06 room type, HC-05 capacity, HC-02 room conflict,
     * HC-09 room availability, HC-08 mandatory specific room.
     */
    public ArrayList<String> checkRoom(Session s, TimeSlot slot, Room r) {
        ArrayList<String> violations = new ArrayList<>();
        if (s == null || slot == null || r == null) {
            return violations;
        }
        addIfViolation(violations, checkRoomType(s, r));
        addIfViolation(violations, checkRoomCapacity(s, r));
        addIfViolation(violations, checkRoomConflict(s, slot, r));
        addIfViolation(violations, checkRoomAvailability(slot, r));
        addIfViolation(violations, checkSpecificRoom(s, r));
        return violations;
    }

    private void addIfViolation(ArrayList<String> list, String msg) {
        if (msg != null && !msg.isEmpty()) {
            list.add(msg);
        }
    }

    public ArrayList<String> checkSoft(Session s, TimeSlot slot) {
        ArrayList<String> warnings = new ArrayList<>();
        if (s == null || slot == null) {
            return warnings;
        }

        // SC-01: Theory before laboratory (unless course has LAB_BEFORE_THEORY request)
        if (!hasLabBeforeTheoryRequest(s.getCourse().getCode())) {
            if (s.getType() == SessionType.LAB) {
                Session theory = findCourseSession(s.getCourse(), SessionType.THEORY);
                if (theory != null && theory.isScheduled() && isBefore(slot, theory.getSlot())) {
                    warnings.add("SC-01 " + s.getName() + " is placed before "
                            + theory.getName() + " (" + slot + " < " + theory.getSlot() + ")");
                }
            } else if (s.getType() == SessionType.THEORY) {
                Session lab = findCourseSession(s.getCourse(), SessionType.LAB);
                if (lab != null && lab.isScheduled() && isBefore(lab.getSlot(), slot)) {
                    warnings.add("SC-01 " + lab.getName() + " is placed before "
                            + s.getName() + " (" + lab.getSlot() + " < " + slot + ")");
                }
            }
        }

        // SC-02: Instructor preferred time
        Instructor instructor = s.getCourse().getInstructor();
        if (!instructor.prefers(slot)) {
            String prefDesc = "MORNING".equalsIgnoreCase(instructor.getPreferredTime())
                    ? "morning hours"
                    : "afternoon hours";
            warnings.add("SC-02 " + s.getName() + ": " + instructor.getName()
                    + " prefers " + prefDesc + "; placed at " + slot);
        }

        // SC-02: Preferred special requests (FIXED_TIME, UNAVAILABLE_DAY)
        if (requests != null) {
            for (SpecialRequest req : requests) {
                if (!req.isMandatory() && req.appliesTo(s)) {
                    if (req.getType() == RequestType.FIXED_TIME
                            && req.getSlot() != null
                            && !req.getSlot().equals(slot)) {
                        warnings.add("SC-02 " + s.getName() + ": preferred time "
                                + req.getSlot() + " not met; placed at " + slot);
                    } else if (req.getType() == RequestType.UNAVAILABLE_DAY
                            && req.getSlot() != null
                            && req.getSlot().overlaps(slot)) {
                        warnings.add("SC-02 " + s.getName() + ": " + instructor.getName()
                                + " prefers not to teach on " + fullDayName(req.getSlot().getDay())
                                + "; placed at " + slot);
                    }
                }
            }
        }

        // SC-03: Avoiding unnecessary gaps in a year group's day
        addGapWarnings(warnings, s, slot);

        return warnings;
    }

    public String checkPreferredRoom(Session s, Room r) {
        if (s == null || r == null || requests == null) {
            return null;
        }
        for (SpecialRequest req : requests) {
            if (!req.isMandatory()
                    && req.getType() == RequestType.SPECIFIC_ROOM
                    && req.appliesTo(s)
                    && req.getRoomId() != null
                    && !req.getRoomId().equalsIgnoreCase(r.getRoomId())) {
                return "SC-02 " + s.getName() + ": preferred room "
                        + req.getRoomId() + " not available; placed in " + r.getRoomId();
            }
        }
        return null;
    }

    private boolean hasLabBeforeTheoryRequest(String courseCode) {
        if (requests == null || courseCode == null) {
            return false;
        }
        for (SpecialRequest req : requests) {
            if (req.getType() == RequestType.LAB_BEFORE_THEORY
                    && req.getCourseCode().equalsIgnoreCase(courseCode)) {
                return true;
            }
        }
        return false;
    }

    private Session findCourseSession(Course course, SessionType type) {
        for (Session session : course.getSessions()) {
            if (session.getType() == type) {
                return session;
            }
        }
        return null;
    }

    private boolean isBefore(TimeSlot labSlot, TimeSlot theorySlot) {
        if (labSlot.getDay() < theorySlot.getDay()) {
            return true;
        }
        if (labSlot.getDay() == theorySlot.getDay()) {
            return labSlot.getStartHour() < theorySlot.getEndHour();
        }
        return false;
    }

    private void addGapWarnings(ArrayList<String> warnings, Session s, TimeSlot candidateSlot) {
        int year = s.getCourse().getYear();
        int day = candidateSlot.getDay();

        ArrayList<TimeSlot> daySlots = new ArrayList<>();
        daySlots.add(candidateSlot);
        for (Session other : timetable.getScheduled()) {
            if (other == s) {
                continue;
            }
            if (other.getCourse().getYear() == year && other.getSlot().getDay() == day) {
                daySlots.add(other.getSlot());
            }
        }
        if (daySlots.size() < 2) {
            return;
        }

        for (int i = 0; i < daySlots.size() - 1; i++) {
            for (int j = i + 1; j < daySlots.size(); j++) {
                if (daySlots.get(i).getStartHour() > daySlots.get(j).getStartHour()) {
                    TimeSlot temp = daySlots.get(i);
                    daySlots.set(i, daySlots.get(j));
                    daySlots.set(j, temp);
                }
            }
        }

        for (int i = 0; i < daySlots.size() - 1; i++) {
            TimeSlot prev = daySlots.get(i);
            TimeSlot next = daySlots.get(i + 1);
            if (next.getStartHour() > prev.getEndHour()) {
                if (prev == candidateSlot || next == candidateSlot) {
                    int gap = next.getStartHour() - prev.getEndHour();
                    warnings.add(String.format(
                            "SC-03 Year %d will have a %d-hour gap on %s (%02d:00-%02d:00)",
                            year, gap, fullDayName(day), prev.getEndHour(), next.getStartHour()));
                }
            }
        }
    }

    private String checkInstructorConflict(Session s, TimeSlot slot) {
        Instructor instructor = s.getCourse().getInstructor();
        for (Session other : timetable.getScheduled()) {
            if (other == s) {
                continue;
            }
            if (other.getCourse().getInstructor().getInstructorId().equals(instructor.getInstructorId())
                    && other.getSlot().overlaps(slot)) {
                return "HC-01 Instructor conflict: " + instructor.getName()
                        + " already teaches " + other.getName() + " on " + other.getSlot();
            }
        }
        return null;
    }

    private String checkRoomConflict(Session s, TimeSlot slot, Room r) {
        for (Session other : timetable.getScheduled()) {
            if (other == s) {
                continue;
            }
            if (other.getRoom().getRoomId().equals(r.getRoomId())
                    && other.getSlot().overlaps(slot)) {
                return "HC-02 Room conflict: " + r.getRoomId()
                        + " is used by " + other.getName() + " on " + other.getSlot();
            }
        }
        return null;
    }

    private String checkYearGroupConflict(Session s, TimeSlot slot) {
        int year = s.getCourse().getYear();
        for (Session other : timetable.getScheduled()) {
            if (other == s) {
                continue;
            }
            if (other.getCourse().getYear() == year && other.getSlot().overlaps(slot)) {
                return "HC-03 Year-group conflict: Year " + year
                        + " already has " + other.getName() + " on " + other.getSlot();
            }
        }
        return null;
    }

    private String checkWorkingHours(Session s, TimeSlot slot) {
        if (!slot.isWithinWorkingHours()) {
            return String.format(
                    "HC-04 Working hours: %s (%d h) cannot start at %02d:00; sessions must be Mon-Fri 09:00-17:00",
                    s.getName(), s.getHours(), slot.getStartHour());
        }
        return null;
    }

    private String checkRoomCapacity(Session s, Room r) {
        if (!r.isSuitableFor(s) && r.getCapacity() < s.getCourse().getStudents()) {
            return "HC-05 Room capacity: " + r.getRoomId() + " (capacity " + r.getCapacity()
                    + ") is too small for " + s.getName() + " ("
                    + s.getCourse().getStudents() + " students)";
        }
        return null;
    }

    private String checkRoomType(Session s, Room r) {
        if (!r.isSuitableFor(s) && r.getType() != s.getRequiredRoomType()) {
            return "HC-06 Room type: " + s.getName() + " requires a "
                    + formatRoomType(s.getRequiredRoomType()) + ", but "
                    + r.getRoomId() + " is a " + formatRoomType(r.getType());
        }
        return null;
    }

    private String formatRoomType(RoomType type) {
        return type == RoomType.LABORATORY ? "Laboratory" : "Classroom";
    }

    private String checkInstructorAvailability(Session s, TimeSlot slot) {
        Instructor instructor = s.getCourse().getInstructor();
        if (!instructor.isAvailable(slot)) {
            for (TimeSlot unavailable : instructor.getUnavailableSlots()) {
                if (unavailable.overlaps(slot)) {
                    if (isWholeDay(unavailable)) {
                        return "HC-07 Instructor availability: " + instructor.getName()
                                + " is unavailable on " + fullDayName(unavailable.getDay());
                    }
                    return "HC-07 Instructor availability: " + instructor.getName()
                            + " is unavailable on " + unavailable;
                }
            }
            return "HC-07 Instructor availability: " + instructor.getName()
                    + " is unavailable on " + slot;
        }
        return null;
    }

    private String checkFixedTime(Session s, TimeSlot slot) {
        if (requests == null || s == null || slot == null) {
            return null;
        }
        for (SpecialRequest req : requests) {
            if (req.isMandatory()
                    && req.getType() == RequestType.FIXED_TIME
                    && req.appliesTo(s)
                    && req.getSlot() != null
                    && !req.getSlot().equals(slot)) {
                return "HC-08 Fixed time: " + s.getName() + " must be on " + req.getSlot();
            }
        }
        return null;
    }

    private String checkSpecificRoom(Session s, Room r) {
        if (requests == null || s == null || r == null) {
            return null;
        }
        for (SpecialRequest req : requests) {
            if (req.isMandatory()
                    && req.getType() == RequestType.SPECIFIC_ROOM
                    && req.appliesTo(s)
                    && req.getRoomId() != null
                    && !req.getRoomId().equalsIgnoreCase(r.getRoomId())) {
                return "HC-08 Specific room: " + s.getName() + " must use room " + req.getRoomId();
            }
        }
        return null;
    }

    private String checkRoomAvailability(TimeSlot slot, Room r) {
        if (!r.isAvailable(slot)) {
            for (TimeSlot unavailable : r.getUnavailableSlots()) {
                if (unavailable.overlaps(slot)) {
                    if (isWholeDay(unavailable)) {
                        return "HC-09 Room availability: " + r.getRoomId()
                                + " is unavailable on " + fullDayName(unavailable.getDay());
                    }
                    return "HC-09 Room availability: " + r.getRoomId()
                            + " is unavailable on " + unavailable;
                }
            }
            return "HC-09 Room availability: " + r.getRoomId() + " is unavailable on " + slot;
        }
        return null;
    }

    private boolean isWholeDay(TimeSlot slot) {
        return slot.getStartHour() == TimeSlot.FIRST_HOUR
                && slot.getEndHour() == TimeSlot.LAST_HOUR;
    }

    private String fullDayName(int day) {
        if (day >= 0 && day < FULL_DAY_NAMES.length) {
            return FULL_DAY_NAMES[day];
        }
        return "Day" + day;
    }
}
