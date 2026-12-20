import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * Builds the readable timetable views and reports (Screens 4, 5, 7) and writes them,
 * together with classroom request emails, to text and CSV files.
 */
public class ReportGenerator {
    private static final String GRID_BORDER =
            "+-------------+----------------+----------------+----------------+----------------+----------------+";
    private static final String LINE =
            "--------------------------------------------------------------------------------------------";

    private Timetable timetable;

    public ReportGenerator(Timetable timetable) {
        this.timetable = timetable;
    }

    // ------------------------------------------------------------------
    // Screen output (each print method prints the text built by a build method,
    // so the screen and the saved file always show the same content)
    // ------------------------------------------------------------------

    public void printYearTimetable(int year) {
        System.out.print(buildYearTimetable(year));
    }

    public void printAllSessions() {
        System.out.print(buildAllSessions());
    }

    public void printUnscheduled() {
        System.out.print(buildUnscheduled());
    }

    // ------------------------------------------------------------------
    // Text builders
    // ------------------------------------------------------------------

    /** Screen 4: 5 x 8 grid of one year group, session details and that year's unscheduled sessions. */
    public String buildYearTimetable(int year) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%n=== WEEKLY TIMETABLE - YEAR %d ===%n", year));
        sb.append(GRID_BORDER).append(String.format("%n"));
        sb.append(String.format("| %-11s | %-14s | %-14s | %-14s | %-14s | %-14s |%n",
                "Time", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"));
        sb.append(GRID_BORDER).append(String.format("%n"));

        ArrayList<Session> yearSessions = timetable.getByYear(year);
        for (int hour = TimeSlot.FIRST_HOUR; hour < TimeSlot.LAST_HOUR; hour++) {
            String timeLabel = String.format("%02d:00-%02d:00", hour, hour + 1);
            String[] cells = new String[TimeSlot.DAY_NAMES.length];
            for (int day = 0; day < TimeSlot.DAY_NAMES.length; day++) {
                cells[day] = "";
                for (Session s : yearSessions) {
                    if (s.isScheduled()) {
                        TimeSlot ts = s.getSlot();
                        if (ts.getDay() == day && hour >= ts.getStartHour() && hour < ts.getEndHour()) {
                            cells[day] = s.getName() + " " + s.getRoom().getRoomId();
                            break;
                        }
                    }
                }
            }
            sb.append(String.format("| %-11s | %-14s | %-14s | %-14s | %-14s | %-14s |%n",
                    timeLabel, cells[0], cells[1], cells[2], cells[3], cells[4]));
        }
        sb.append(GRID_BORDER).append(String.format("%n"));
        sb.append(String.format("T = Theory, L = Laboratory%n%n"));

        sb.append(String.format("Session details:%n"));
        boolean anyScheduled = false;
        for (Session s : yearSessions) {
            if (s.isScheduled()) {
                anyScheduled = true;
                sb.append(String.format("  %-10s %-36s %-14s %-16s %s%n",
                        s.getName(),
                        s.getCourse().getTitle(),
                        s.getCourse().getInstructor().getName(),
                        s.getSlot(),
                        s.getRoom().getRoomId()));
            }
        }
        if (!anyScheduled) {
            sb.append(String.format("  (No scheduled sessions for Year %d)%n", year));
        }

        boolean headerPrinted = false;
        for (Session s : yearSessions) {
            if (!s.isScheduled()) {
                if (!headerPrinted) {
                    sb.append(String.format("%nNot scheduled for Year %d (see option 5):%n", year));
                    headerPrinted = true;
                }
                sb.append(String.format("  %-10s (%d h, %d students) [%s] %s%n",
                        s.getName(), s.getHours(), s.getCourse().getStudents(),
                        formatProblemType(s.getProblemType()), reasonOf(s)));
            }
        }
        return sb.toString();
    }

    /** Option 4: every scheduled session with title, year, instructor, day/time and room. */
    public String buildAllSessions() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%n=== ALL SCHEDULED SESSIONS ===%n"));
        ArrayList<Session> scheduled = timetable.getScheduled();
        if (scheduled.isEmpty()) {
            sb.append(String.format("No sessions are currently scheduled.%n"));
            return sb.toString();
        }
        sb.append(String.format("%-10s %-36s %-5s %-14s %-16s %-6s%n",
                "Session", "Course Title", "Year", "Instructor", "Day & Time", "Room"));
        sb.append(LINE).append(String.format("%n"));
        for (Session s : scheduled) {
            sb.append(String.format("%-10s %-36s %-5d %-14s %-16s %-6s%n",
                    s.getName(),
                    s.getCourse().getTitle(),
                    s.getCourse().getYear(),
                    s.getCourse().getInstructor().getName(),
                    s.getSlot(),
                    s.getRoom().getRoomId()));
        }
        return sb.toString();
    }

    /** Screen 5: unscheduled sessions with problem type and reason, then soft-constraint warnings. */
    public String buildUnscheduled() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%n=== UNSCHEDULED SESSIONS ===%n"));
        ArrayList<Session> unscheduled = timetable.getUnscheduled();
        if (unscheduled.isEmpty()) {
            sb.append(String.format("All sessions are scheduled.%n"));
        } else {
            sb.append(String.format("%-3s %-10s %-5s %-6s %-9s %-13s %s%n",
                    "#", "Session", "Year", "Hours", "Students", "Problem type", "Reason"));
            sb.append(LINE).append(String.format("%n"));
            int idx = 1;
            boolean hasNoRoom = false;
            boolean hasConstraint = false;
            for (Session s : unscheduled) {
                sb.append(String.format("%-3d %-10s %-5d %-6d %-9d %-13s %s%n",
                        idx++,
                        s.getName(),
                        s.getCourse().getYear(),
                        s.getHours(),
                        s.getCourse().getStudents(),
                        formatProblemType(s.getProblemType()),
                        reasonOf(s)));
                if (s.getProblemType() == ProblemType.NO_ROOM) {
                    hasNoRoom = true;
                } else {
                    hasConstraint = true;
                }
            }
            sb.append(String.format("%n"));
            if (hasNoRoom) {
                sb.append(String.format("-> Sessions marked NO ROOM can be solved with a classroom request (option 7).%n"));
            }
            if (hasConstraint) {
                sb.append(String.format("-> Sessions marked CONSTRAINT must be resolved by the coordinator "
                        + "(change the request or contact the instructor).%n"));
            }
        }

        sb.append(String.format("%n=== SOFT-CONSTRAINT WARNINGS ===%n"));
        if (timetable.getWarnings().isEmpty()) {
            sb.append(String.format("No soft-constraint warnings.%n"));
        } else {
            for (String w : timetable.getWarnings()) {
                sb.append(String.format("  [WARN] %s%n", w));
            }
        }
        return sb.toString();
    }

    /**
     * Screen 7: formal classroom request email for a NO ROOM session (FR-07).
     * slot is the suggested time; it may be null when no common free time exists.
     */
    public String createEmailDraft(Session s, TimeSlot slot) {
        Course c = s.getCourse();
        String blockType = (s.getType() == SessionType.LAB) ? "Laboratory" : "Theory";
        String roomType = (s.getRequiredRoomType() == RoomType.LABORATORY) ? "Laboratory" : "Classroom";
        String preferredTime = (slot != null)
                ? slot.getFullDayName() + ", " + slot.formatHours()
                : "Flexible (no common free time found; to be arranged)";

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Subject: Classroom Request - %s%n%n", c.getCode()));
        sb.append(String.format("Dear Student Affairs Office,%n%n"));
        sb.append(String.format("We are preparing the department course timetable for the upcoming semester.%n"));
        sb.append(String.format("A suitable room could not be assigned for the following session:%n%n"));
        sb.append(String.format("Course: %s - %s (%s)%n", c.getCode(), c.getTitle(), blockType));
        sb.append(String.format("Session: %s (%d hours)%n", s.getName(), s.getHours()));
        sb.append(String.format("Number of Students: %d%n", c.getStudents()));
        sb.append(String.format("Required Room Type: %s%n", roomType));
        sb.append(String.format("Preferred Time: %s%n%n", preferredTime));
        sb.append(String.format("We kindly request your assistance in identifying an available room%n"));
        sb.append(String.format("that meets these requirements.%n%n"));
        sb.append(String.format("Best regards,%n"));
        sb.append(String.format("Department Timetable Coordinator%n"));
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // File output (FR-08, FR-24)
    // ------------------------------------------------------------------

    /** Saves all four year-group timetables, the scheduled list, unscheduled list and warnings as text. */
    public boolean saveTimetable(String path) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("==================================================%n"));
        sb.append(String.format("  DEPARTMENT COURSE TIMETABLE MANAGEMENT SYSTEM%n"));
        sb.append(String.format("  Generated timetable (all year groups)%n"));
        sb.append(String.format("==================================================%n"));
        for (int year = 1; year <= 4; year++) {
            sb.append(buildYearTimetable(year));
        }
        sb.append(buildAllSessions());
        sb.append(buildUnscheduled());
        return saveText(path, sb.toString());
    }

    /** Saves one row per session (scheduled and unscheduled) as CSV. */
    public boolean saveTimetableCsv(String path) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("session,courseCode,title,year,instructor,type,hours,students,status,day,start,end,room,problemType,reason%n"));
        for (Session s : timetable.getSessions()) {
            Course c = s.getCourse();
            sb.append(csv(s.getName())).append(',');
            sb.append(csv(c.getCode())).append(',');
            sb.append(csv(c.getTitle())).append(',');
            sb.append(c.getYear()).append(',');
            sb.append(csv(c.getInstructor().getName())).append(',');
            sb.append(s.getType() == SessionType.LAB ? "LAB" : "THEORY").append(',');
            sb.append(s.getHours()).append(',');
            sb.append(c.getStudents()).append(',');
            if (s.isScheduled()) {
                TimeSlot ts = s.getSlot();
                sb.append("SCHEDULED,");
                sb.append(TimeSlot.DAY_NAMES[ts.getDay()]).append(',');
                sb.append(String.format("%02d:00,%02d:00,", ts.getStartHour(), ts.getEndHour()));
                sb.append(csv(s.getRoom().getRoomId())).append(",,");
            } else {
                sb.append("UNSCHEDULED,,,,,");
                sb.append(formatProblemType(s.getProblemType())).append(',');
                sb.append(csv(reasonOf(s)));
            }
            sb.append(String.format("%n"));
        }
        return saveText(path, sb.toString());
    }

    /** Writes text to a file (UTF-8), creating the parent folder if needed. Returns false on any error. */
    public boolean saveText(String path, String text) {
        File file = new File(path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false;
        }
        try (PrintWriter out = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            out.print(text);
            return !out.checkError();
        } catch (IOException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String reasonOf(Session s) {
        return (s.getProblemReason() != null) ? s.getProblemReason() : "not scheduled";
    }

    /** Puts a CSV field in quotes when it contains a comma or a quote. */
    private String csv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String formatProblemType(ProblemType type) {
        if (type == ProblemType.NO_ROOM) {
            return "NO ROOM";
        }
        if (type == ProblemType.CONSTRAINT) {
            return "CONSTRAINT";
        }
        return "UNSCHEDULED";
    }
}
