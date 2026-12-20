import java.util.ArrayList;

public class Scheduler {
    private Timetable timetable;
    private ConstraintChecker checker;
    private ArrayList<Room> rooms;
    private ArrayList<SpecialRequest> requests;
    private ArrayList<String> log;
    private int lastRejectedCount;
    private String lastFailureReason;
    private boolean lastFailureOnlyRoomBusy;

    public Scheduler(Timetable timetable, ConstraintChecker checker,
                     ArrayList<Room> rooms, ArrayList<SpecialRequest> requests) {
        this.timetable = timetable;
        this.checker = checker;
        this.rooms = rooms;
        this.requests = requests;
        this.log = new ArrayList<>();
    }

    public void generateTimetable() {
        timetable.clearAssignments();
        log.clear();

        // Step 1/2: Process mandatory fixed-time requests first (FR-14, HC-08)
        log.add("Step 1/2: Processing fixed-time requests...");
        scheduleFixedSessions();

        // Step 2/2: Schedule remaining sessions in greedy order
        log.add("Step 2/2: Scheduling remaining sessions...");
        ArrayList<Session> ordered = sortSessions();
        for (Session s : ordered) {
            if (s.isScheduled() || s.getProblemType() != null) {
                continue;
            }
            scheduleSession(s);
        }
    }

    private void scheduleFixedSessions() {
        for (SpecialRequest req : requests) {
            if (req.isMandatory() && req.getType() == RequestType.FIXED_TIME) {
                for (Session s : timetable.getSessions()) {
                    if (req.appliesTo(s) && !s.isScheduled() && s.getProblemType() == null) {
                        TimeSlot fixedSlot = req.getSlot();
                        SpecialRequest specificRoomReq = findRequest(s, RequestType.SPECIFIC_ROOM, true);

                        if (specificRoomReq == null && !hasSuitableRoom(s)) {
                            String kind = (s.getRequiredRoomType() == RoomType.LABORATORY)
                                    ? "laboratory"
                                    : "classroom";
                            String reason = "HC-05: no " + kind + " with capacity >= "
                                    + s.getCourse().getStudents();
                            s.markUnscheduled(ProblemType.NO_ROOM, reason);
                            log.add(String.format("  [FAIL] %-10s %s", s.getName(), reason));
                            continue;
                        }

                        Room assignedRoom = findRoom(s, fixedSlot);
                        if (assignedRoom != null) {
                            s.assign(fixedSlot, assignedRoom);
                            log.add(String.format("  [OK]   %-10s -> %s, Room %s (fixed by request)",
                                    s.getName(), fixedSlot, assignedRoom.getRoomId()));
                            recordSoftWarnings(s, fixedSlot, assignedRoom);
                        } else {
                            String detail = (lastFailureReason != null)
                                    ? lastFailureReason
                                    : "HC-08: no valid room at requested fixed time";
                            String reason = "Fixed time " + fixedSlot + " violates " + detail;
                            ProblemType problemType = (specificRoomReq == null && lastFailureOnlyRoomBusy)
                                    ? ProblemType.NO_ROOM
                                    : ProblemType.CONSTRAINT;
                            s.markUnscheduled(problemType, reason);
                            log.add(String.format("  [FAIL] %-10s %s", s.getName(), reason));
                        }
                    }
                }
            }
        }
    }

    private SpecialRequest findRequest(Session s, RequestType type, boolean mandatoryOnly) {
        for (SpecialRequest req : requests) {
            if (req.getType() == type && req.appliesTo(s)) {
                if (!mandatoryOnly || req.isMandatory()) {
                    return req;
                }
            }
        }
        return null;
    }

    private SpecialRequest findPreferredRequest(Session s, RequestType type) {
        for (SpecialRequest req : requests) {
            if (!req.isMandatory() && req.getType() == type && req.appliesTo(s)) {
                return req;
            }
        }
        return null;
    }

    private ArrayList<Session> sortSessions() {
        ArrayList<Session> sorted = new ArrayList<>(timetable.getSessions());
        for (int i = 0; i < sorted.size() - 1; i++) {
            for (int j = i + 1; j < sorted.size(); j++) {
                if (compareSessions(sorted.get(i), sorted.get(j)) > 0) {
                    Session temp = sorted.get(i);
                    sorted.set(i, sorted.get(j));
                    sorted.set(j, temp);
                }
            }
        }
        return sorted;
    }

    private int compareSessions(Session a, Session b) {
        int studentCmp = Integer.compare(
                b.getCourse().getStudents(), a.getCourse().getStudents());
        if (studentCmp != 0) {
            return studentCmp;
        }
        if (a.getCourse().getCode().equalsIgnoreCase(b.getCourse().getCode())) {
            if (a.getType() != b.getType()) {
                return a.getType() == SessionType.THEORY ? -1 : 1;
            }
        }
        int hourCmp = Integer.compare(b.getHours(), a.getHours());
        if (hourCmp != 0) {
            return hourCmp;
        }
        if (a.getType() != b.getType()) {
            return a.getType() == SessionType.THEORY ? -1 : 1;
        }
        return a.getName().compareToIgnoreCase(b.getName());
    }

    private boolean scheduleSession(Session s) {
        SpecialRequest mandatorySpecificRoom = findRequest(s, RequestType.SPECIFIC_ROOM, true);
        if (mandatorySpecificRoom != null) {
            Room requestedRoom = findRoomById(mandatorySpecificRoom.getRoomId());
            if (requestedRoom == null || !requestedRoom.isSuitableFor(s)) {
                String reason = "SPECIFIC_ROOM " + mandatorySpecificRoom.getRoomId()
                        + ": requested room does not satisfy room type or capacity";
                s.markUnscheduled(ProblemType.CONSTRAINT, reason);
                log.add(String.format("  [FAIL] %-10s %s", s.getName(), reason));
                return false;
            }
        } else if (!hasSuitableRoom(s)) {
            String kind = (s.getRequiredRoomType() == RoomType.LABORATORY)
                    ? "laboratory"
                    : "classroom";
            String reason = "HC-05: no " + kind + " with capacity >= " + s.getCourse().getStudents();
            s.markUnscheduled(ProblemType.NO_ROOM, reason);
            log.add(String.format("  [FAIL] %-10s %s", s.getName(), reason));
            return false;
        }

        int totalRejected = 0;
        String lastReason = null;
        boolean allFailuresRoomOnly = true;

        ArrayList<TimeSlot> candidateSlots = buildCandidateSlots(s);
        for (TimeSlot candidateSlot : candidateSlots) {
            Room assignedRoom = findRoom(s, candidateSlot);
            if (assignedRoom != null) {
                totalRejected += lastRejectedCount;
                s.assign(candidateSlot, assignedRoom);
                StringBuilder note = new StringBuilder();
                if (mandatorySpecificRoom != null) {
                    note.append(" (special request: must use ")
                            .append(mandatorySpecificRoom.getRoomId()).append(")");
                }
                if (totalRejected > 0) {
                    note.append(" (after ").append(totalRejected).append(" rejected attempt")
                            .append(totalRejected == 1 ? "" : "s").append(")");
                }
                log.add(String.format("  [OK]   %-10s -> %s, Room %s%s",
                        s.getName(), candidateSlot, assignedRoom.getRoomId(), note.toString()));
                recordSoftWarnings(s, candidateSlot, assignedRoom);
                return true;
            }
            totalRejected += lastRejectedCount;
            if (lastFailureReason != null) {
                lastReason = lastFailureReason;
            }
            if (!lastFailureOnlyRoomBusy) {
                allFailuresRoomOnly = false;
            }
        }

        if (mandatorySpecificRoom != null) {
            String reason = "SPECIFIC_ROOM " + mandatorySpecificRoom.getRoomId()
                    + ": room busy or unavailable in all free slots";
            s.markUnscheduled(ProblemType.CONSTRAINT, reason);
            log.add(String.format("  [FAIL] %-10s %s", s.getName(), reason));
        } else if (allFailuresRoomOnly) {
            String reason = "HC-02/HC-09: all suitable rooms are busy or unavailable in all free slots";
            s.markUnscheduled(ProblemType.NO_ROOM, reason);
            log.add(String.format("  [FAIL] %-10s %s", s.getName(), reason));
        } else {
            String reason = (lastReason != null)
                    ? lastReason
                    : "HC-01/HC-03: no conflict-free time slot available";
            s.markUnscheduled(ProblemType.CONSTRAINT, reason);
            log.add(String.format("  [FAIL] %-10s %s", s.getName(), reason));
        }
        return false;
    }

    private void recordSoftWarnings(Session s, TimeSlot slot, Room room) {
        ArrayList<String> softWarnings = checker.checkSoft(s, slot);
        String prefRoomWarning = checker.checkPreferredRoom(s, room);
        if (prefRoomWarning != null) {
            softWarnings.add(prefRoomWarning);
        }
        for (String w : softWarnings) {
            timetable.addWarning(w);
            log.add(String.format("  [WARN] %-10s %s", s.getName(), w));
        }
    }

    private ArrayList<TimeSlot> buildCandidateSlots(Session s) {
        ArrayList<TimeSlot> tier0 = new ArrayList<>();
        ArrayList<TimeSlot> tier1 = new ArrayList<>();
        ArrayList<TimeSlot> tier2 = new ArrayList<>();
        ArrayList<TimeSlot> tier3 = new ArrayList<>();

        SpecialRequest prefFixed = findPreferredRequest(s, RequestType.FIXED_TIME);
        if (prefFixed != null && prefFixed.getSlot() != null && prefFixed.getSlot().isWithinWorkingHours()) {
            tier0.add(prefFixed.getSlot());
        }

        boolean enforceTheoryBeforeLab = (s.getType() == SessionType.LAB)
                && !hasLabBeforeTheoryRequest(s.getCourse().getCode());
        TimeSlot theorySlot = null;
        if (enforceTheoryBeforeLab) {
            for (Session cs : s.getCourse().getSessions()) {
                if (cs.getType() == SessionType.THEORY && cs.isScheduled()) {
                    theorySlot = cs.getSlot();
                    break;
                }
            }
        }

        int maxStartHour = TimeSlot.LAST_HOUR - s.getHours();
        for (int day = 0; day < TimeSlot.DAY_NAMES.length; day++) {
            for (int startHour = TimeSlot.FIRST_HOUR; startHour <= maxStartHour; startHour++) {
                TimeSlot slot = new TimeSlot(day, startHour, s.getHours());
                if (tier0.contains(slot)) {
                    continue;
                }
                boolean prefersTime = s.getCourse().getInstructor().prefers(slot);
                boolean avoidsPrefUnavail = !isOnPreferredUnavailableDay(s, slot);
                boolean afterTheory = (theorySlot == null) || isAfterTheory(slot, theorySlot);

                if (prefersTime && avoidsPrefUnavail && afterTheory) {
                    tier1.add(slot);
                } else if (afterTheory && avoidsPrefUnavail) {
                    tier2.add(slot);
                } else {
                    tier3.add(slot);
                }
            }
        }

        ArrayList<TimeSlot> ordered = new ArrayList<>();
        ordered.addAll(tier0);
        ordered.addAll(tier1);
        ordered.addAll(tier2);
        ordered.addAll(tier3);
        return ordered;
    }

    private boolean hasLabBeforeTheoryRequest(String courseCode) {
        for (SpecialRequest req : requests) {
            if (req.getType() == RequestType.LAB_BEFORE_THEORY
                    && req.getCourseCode().equalsIgnoreCase(courseCode)) {
                return true;
            }
        }
        return false;
    }

    private boolean isOnPreferredUnavailableDay(Session s, TimeSlot slot) {
        for (SpecialRequest req : requests) {
            if (!req.isMandatory()
                    && req.getType() == RequestType.UNAVAILABLE_DAY
                    && req.appliesTo(s)
                    && req.getSlot() != null
                    && req.getSlot().overlaps(slot)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAfterTheory(TimeSlot labSlot, TimeSlot theorySlot) {
        if (labSlot.getDay() > theorySlot.getDay()) {
            return true;
        }
        return labSlot.getDay() == theorySlot.getDay()
                && labSlot.getStartHour() >= theorySlot.getEndHour();
    }

    private Room findRoomById(String roomId) {
        if (roomId == null) {
            return null;
        }
        for (Room r : rooms) {
            if (r.getRoomId().equalsIgnoreCase(roomId)) {
                return r;
            }
        }
        return null;
    }

    private Room findRoom(Session s, TimeSlot slot) {
        lastRejectedCount = 0;
        lastFailureReason = null;
        lastFailureOnlyRoomBusy = true;

        ArrayList<Room> suitableRooms = getSuitableRoomsSorted(s);
        for (Room room : suitableRooms) {
            ArrayList<String> violations = checker.checkHard(s, slot, room);
            if (violations.isEmpty()) {
                return room;
            }
            lastRejectedCount++;
            lastFailureReason = violations.get(0);
            for (String v : violations) {
                if (!v.startsWith("HC-02") && !v.startsWith("HC-09")) {
                    lastFailureOnlyRoomBusy = false;
                }
            }
        }
        return null;
    }

    private ArrayList<Room> getSuitableRoomsSorted(Session s) {
        SpecialRequest mandatorySpecificRoom = findRequest(s, RequestType.SPECIFIC_ROOM, true);
        if (mandatorySpecificRoom != null) {
            ArrayList<Room> onlyRequested = new ArrayList<>();
            Room requested = findRoomById(mandatorySpecificRoom.getRoomId());
            if (requested != null) {
                onlyRequested.add(requested);
            }
            return onlyRequested;
        }

        ArrayList<Room> suitable = new ArrayList<>();
        for (Room r : rooms) {
            if (r.isSuitableFor(s)) {
                suitable.add(r);
            }
        }
        for (int i = 0; i < suitable.size() - 1; i++) {
            for (int j = i + 1; j < suitable.size(); j++) {
                Room a = suitable.get(i);
                Room b = suitable.get(j);
                int capCmp = Integer.compare(a.getCapacity(), b.getCapacity());
                if (capCmp > 0 || (capCmp == 0 && a.getRoomId().compareToIgnoreCase(b.getRoomId()) > 0)) {
                    suitable.set(i, b);
                    suitable.set(j, a);
                }
            }
        }

        SpecialRequest preferredRoomReq = findPreferredRequest(s, RequestType.SPECIFIC_ROOM);
        if (preferredRoomReq != null && preferredRoomReq.getRoomId() != null) {
            for (int i = 0; i < suitable.size(); i++) {
                if (suitable.get(i).getRoomId().equalsIgnoreCase(preferredRoomReq.getRoomId())) {
                    Room pref = suitable.remove(i);
                    suitable.add(0, pref);
                    break;
                }
            }
        }
        return suitable;
    }

    public boolean hasSuitableRoom(Session s) {
        if (s == null) {
            return false;
        }
        for (Room r : rooms) {
            if (r.isSuitableFor(s)) {
                return true;
            }
        }
        return false;
    }

    public ArrayList<String> getLog() {
        return log;
    }

    /**
     * Suggests a time for a classroom request (FR-26): the first candidate slot
     * (preferred slots first) in which the year group and the instructor are both free,
     * i.e. all time-related hard constraints (HC-01, HC-03, HC-04, HC-07, HC-08) hold.
     * Returns null if no such slot exists.
     */
    public TimeSlot suggestSlot(Session s) {
        if (s == null) {
            return null;
        }
        for (TimeSlot slot : buildCandidateSlots(s)) {
            if (checker.checkSlot(s, slot).isEmpty()) {
                return slot;
            }
        }
        return null;
    }
}
