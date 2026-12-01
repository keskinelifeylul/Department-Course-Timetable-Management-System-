import java.io.File;
import java.util.ArrayList;
import java.util.Scanner;

public class ConsoleMenu {
    private Scanner scanner;
    private String dataDir;
    private DataLoader loader;
    private Timetable timetable;
    private Scheduler scheduler;
    private ReportGenerator reports;
    private boolean dataLoaded;

    public ConsoleMenu(String dataDir) {
        this.scanner = new Scanner(System.in);
        this.dataDir = (dataDir == null || dataDir.trim().isEmpty()) ? "data" : dataDir.trim();
        this.loader = new DataLoader();
        this.timetable = new Timetable();
        this.scheduler = null;
        this.reports = new ReportGenerator(timetable);
        this.dataLoaded = false;
    }

    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            System.out.print("Select an option: ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String input = scanner.nextLine().trim();
            int choice;
            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid choice \"" + input + "\". Please enter a number from 0 to 8.");
                continue;
            }

            switch (choice) {
                case 1:
                    loadData();
                    break;
                case 2:
                    generateTimetable();
                    break;
                case 3:
                    viewYearTimetable();
                    break;
                case 4:
                    viewAllSessions();
                    break;
                case 5:
                    viewUnscheduled();
                    break;
                case 6:
                    modifyAssignment();
                    break;
                case 7:
                    classroomRequest();
                    break;
                case 8:
                    saveToFile();
                    break;
                case 0:
                    System.out.println("Goodbye.");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice \"" + input + "\". Please enter a number from 0 to 8.");
                    break;
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("==================================================");
        System.out.println("  DEPARTMENT COURSE TIMETABLE MANAGEMENT SYSTEM");
        System.out.println("         Software Engineering Department");
        System.out.println("==================================================");
        System.out.println("  1. Load input data");
        System.out.println("  2. Generate timetable automatically");
        System.out.println("  3. View timetable by year group");
        System.out.println("  4. View all scheduled sessions");
        System.out.println("  5. View unscheduled sessions and warnings");
        System.out.println("  6. Modify / remove an assignment");
        System.out.println("  7. Generate classroom request email");
        System.out.println("  8. Save timetable to file");
        System.out.println("  0. Exit");
        System.out.println("--------------------------------------------------");
    }

    private void loadData() {
        System.out.println();
        System.out.println("=== LOAD INPUT DATA ===");
        dataLoaded = loader.loadAll(dataDir);

        timetable = new Timetable();
        for (Course course : loader.getCourses().values()) {
            for (Session session : course.createSessions()) {
                timetable.addSession(session);
            }
        }
        reports = new ReportGenerator(timetable);
        scheduler = null;

        printFileStatus(dataDir + "/courses.csv", loader.getCourses().size() + " courses loaded");
        printFileStatus(dataDir + "/instructors.txt", loader.getInstructors().size() + " instructors loaded");
        printFileStatus(dataDir + "/rooms.csv", loader.getRooms().size() + " rooms loaded");

        int mandatoryCount = 0;
        int preferredCount = 0;
        for (SpecialRequest req : loader.getRequests()) {
            if (req.isMandatory()) {
                mandatoryCount++;
            } else {
                preferredCount++;
            }
        }
        printFileStatus(dataDir + "/constraints.txt",
                loader.getRequests().size() + " requests loaded ("
                        + mandatoryCount + " mandatory, " + preferredCount + " preferred)");

        if (!loader.getWarnings().isEmpty()) {
            System.out.println();
            System.out.println("WARNINGS:");
            for (String w : loader.getWarnings()) {
                System.out.println("  " + w);
            }
        }

        System.out.println();
        if (dataLoaded) {
            System.out.println("Data loaded with " + loader.getWarnings().size() + " warning(s). "
                    + timetable.getSessions().size() + " session(s) created.");
        } else {
            System.out.println("Data loading completed with missing/empty required files ("
                    + loader.getWarnings().size() + " warning(s)).");
        }
        System.out.print("Press Enter to return to the main menu...");
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }

    private void printFileStatus(String filePath, String summary) {
        if (new File(filePath).isFile()) {
            System.out.println("Reading " + filePath + " .... " + summary);
        } else {
            System.out.println("Reading " + filePath + " .... NOT FOUND");
        }
    }

    private void generateTimetable() {
        if (!dataLoaded) {
            System.out.println("Please load valid input data first (option 1). Courses and rooms are required.");
            return;
        }
        System.out.println();
        System.out.println("=== AUTOMATIC TIMETABLE GENERATION ===");
        ConstraintChecker checker = new ConstraintChecker(timetable, loader.getRequests());
        ArrayList<Room> roomList = new ArrayList<>(loader.getRooms().values());
        scheduler = new Scheduler(timetable, checker, roomList, loader.getRequests());
        scheduler.generateTimetable();

        for (String line : scheduler.getLog()) {
            System.out.println("  " + line);
        }

        int total = timetable.getSessions().size();
        int scheduledCount = timetable.getScheduled().size();
        int unscheduledCount = timetable.getUnscheduled().size();
        int warningCount = timetable.getWarnings().size();

        System.out.println("--------------------------------------------------");
        System.out.println("SUMMARY: Total sessions: " + total
                + " | Scheduled: " + scheduledCount
                + " | Unscheduled: " + unscheduledCount
                + " | Warnings: " + warningCount);
        System.out.println("--------------------------------------------------");
        waitForEnter();
    }

    private void viewYearTimetable() {
        if (!ensureTimetableReady()) {
            return;
        }
        System.out.print("Enter year group (1-4): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String input = scanner.nextLine().trim();
        int year;
        try {
            year = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("Invalid year group \"" + input + "\". Please enter a number from 1 to 4.");
            return;
        }
        if (year < 1 || year > 4) {
            System.out.println("Invalid year group \"" + input + "\". Please enter a number from 1 to 4.");
            return;
        }
        reports.printYearTimetable(year);
        waitForEnter();
    }

    private void viewAllSessions() {
        if (!ensureTimetableReady()) {
            return;
        }
        reports.printAllSessions();
        waitForEnter();
    }

    private void viewUnscheduled() {
        if (!ensureTimetableReady()) {
            return;
        }
        reports.printUnscheduled();
        waitForEnter();
    }

    private boolean ensureTimetableReady() {
        if (!dataLoaded) {
            System.out.println("Please load input data first (option 1).");
            return false;
        }
        if (scheduler == null) {
            System.out.println("Please generate the timetable first (option 2).");
            return false;
        }
        return true;
    }

    private void waitForEnter() {
        System.out.print("Press Enter to return to the main menu...");
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }

    private void modifyAssignment() {
        if (!ensureTimetableReady()) {
            return;
        }
        System.out.println();
        System.out.println("=== MODIFY / REMOVE AN ASSIGNMENT ===");
        System.out.println("Current sessions:");
        for (Session s : timetable.getSessions()) {
            if (s.isScheduled()) {
                System.out.printf("  %-10s (Year %d, %d h, %d students) -> %s, Room %s%n",
                        s.getName(), s.getCourse().getYear(), s.getHours(),
                        s.getCourse().getStudents(), s.getSlot(), s.getRoom().getRoomId());
            } else {
                System.out.printf("  %-10s (Year %d, %d h, %d students) -> [UNSCHEDULED]%n",
                        s.getName(), s.getCourse().getYear(), s.getHours(),
                        s.getCourse().getStudents());
            }
        }

        System.out.println();
        System.out.print("Enter session name (e.g. SENG201-T) or 0 to cancel: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String sessionInput = scanner.nextLine().trim();
        if (sessionInput.isEmpty() || sessionInput.equals("0")) {
            return;
        }

        Session target = timetable.findSession(sessionInput);
        if (target == null) {
            System.out.println("Session \"" + sessionInput + "\" not found.");
            waitForEnter();
            return;
        }

        System.out.println();
        System.out.println("Selected: " + target.getName() + " - " + target.getCourse().getTitle()
                + " (" + target.getHours() + " h, " + target.getCourse().getStudents()
                + " students, Instructor: " + target.getCourse().getInstructor().getName() + ")");
        if (target.isScheduled()) {
            System.out.println("Current assignment: " + target.getSlot() + ", Room " + target.getRoom().getRoomId());
        } else {
            System.out.println("Current assignment: UNSCHEDULED");
        }
        System.out.println("  1. Move / assign to a new day, start time and room");
        System.out.println("  2. Remove assignment");
        System.out.println("  0. Cancel");
        System.out.print("Select an action: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String action = scanner.nextLine().trim();

        ConstraintChecker checker = new ConstraintChecker(timetable, loader.getRequests());

        if (action.equals("2")) {
            if (!target.isScheduled()) {
                System.out.println(target.getName() + " is already unscheduled.");
            } else {
                target.markUnscheduled(ProblemType.CONSTRAINT, "Assignment removed manually by coordinator");
                refreshTimetableWarnings(checker);
                System.out.println("[OK] Assignment removed. " + target.getName() + " is now listed as unscheduled.");
            }
            waitForEnter();
            return;
        }

        if (!action.equals("1")) {
            if (!action.equals("0")) {
                System.out.println("Invalid action \"" + action + "\".");
            }
            return;
        }

        System.out.println();
        System.out.println("Available rooms:");
        for (Room room : loader.getRooms().values()) {
            System.out.println("  " + room);
        }

        System.out.print("Enter new day (Mon, Tue, Wed, Thu, Fri): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String dayInput = scanner.nextLine().trim();
        int dayIdx = parseDayInput(dayInput);
        if (dayIdx < 0) {
            System.out.println("Invalid day \"" + dayInput + "\". Please enter Mon, Tue, Wed, Thu, or Fri.");
            waitForEnter();
            return;
        }

        System.out.print("Enter start hour (9-16): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String hourInput = scanner.nextLine().trim();
        int startHour = parseHourInput(hourInput);
        if (startHour < 0) {
            System.out.println("Invalid start hour \"" + hourInput + "\". Please enter a whole number (e.g. 9 or 13).");
            waitForEnter();
            return;
        }

        System.out.print("Enter room ID: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String roomInput = scanner.nextLine().trim();
        Room targetRoom = findRoomIgnoreCase(roomInput);
        if (targetRoom == null) {
            System.out.println("Room \"" + roomInput + "\" not found.");
            waitForEnter();
            return;
        }

        TimeSlot newSlot = new TimeSlot(dayIdx, startHour, target.getHours());
        ArrayList<String> hardViolations = checker.checkHard(target, newSlot, targetRoom);
        if (!hardViolations.isEmpty()) {
            System.out.println();
            System.out.println("Change rejected. Hard-constraint violation(s):");
            for (String v : hardViolations) {
                System.out.println("  [X] " + v);
            }
            waitForEnter();
            return;
        }

        ArrayList<String> softWarnings = checker.checkSoft(target, newSlot);
        String prefRoomWarning = checker.checkPreferredRoom(target, targetRoom);
        if (prefRoomWarning != null) {
            softWarnings.add(prefRoomWarning);
        }

        if (!softWarnings.isEmpty()) {
            System.out.println();
            System.out.println("Soft-constraint warning(s):");
            for (String w : softWarnings) {
                System.out.println("  [!] " + w);
            }
            System.out.print("Apply the change anyway? (y/n): ");
            if (!scanner.hasNextLine()) {
                return;
            }
            String confirm = scanner.nextLine().trim();
            if (!confirm.equalsIgnoreCase("y") && !confirm.equalsIgnoreCase("yes")) {
                System.out.println("Change cancelled.");
                waitForEnter();
                return;
            }
        }

        target.assign(newSlot, targetRoom);
        refreshTimetableWarnings(checker);
        System.out.println("[OK] " + target.getName() + " assigned to " + newSlot + ", Room " + targetRoom.getRoomId());
        waitForEnter();
    }

    private void refreshTimetableWarnings(ConstraintChecker checker) {
        timetable.getWarnings().clear();
        for (Session s : timetable.getScheduled()) {
            ArrayList<String> softWarnings = checker.checkSoft(s, s.getSlot());
            String prefRoomWarning = checker.checkPreferredRoom(s, s.getRoom());
            if (prefRoomWarning != null) {
                softWarnings.add(prefRoomWarning);
            }
            for (String w : softWarnings) {
                if (!timetable.getWarnings().contains(w)) {
                    timetable.addWarning(w);
                }
            }
        }
    }

    private int parseDayInput(String input) {
        String[] fullNames = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};
        for (int i = 0; i < TimeSlot.DAY_NAMES.length; i++) {
            if (TimeSlot.DAY_NAMES[i].equalsIgnoreCase(input)
                    || fullNames[i].equalsIgnoreCase(input)) {
                return i;
            }
        }
        return -1;
    }

    private int parseHourInput(String input) {
        String normalized = input.trim();
        if (normalized.endsWith(":00")) {
            normalized = normalized.substring(0, normalized.length() - 3);
        }
        try {
            return Integer.parseInt(normalized);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private Room findRoomIgnoreCase(String roomId) {
        for (Room room : loader.getRooms().values()) {
            if (room.getRoomId().equalsIgnoreCase(roomId)) {
                return room;
            }
        }
        return null;
    }

    private void classroomRequest() {
        System.out.println("Generate classroom request email: not implemented yet (planned for V4).");
    }

    private void saveToFile() {
        System.out.println("Save timetable to file: not implemented yet (planned for V4).");
    }
}
