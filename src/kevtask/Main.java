package kevtask;

import java.io.IOException;
import java.util.List;

/**
 * Entry point for the Task Tracker CLI.
 *
 * Responsibilities:
 *  - Parse the command-line arguments (positional: command, then its args)
 *  - Dispatch to the right TaskStore operation
 *  - Print user-friendly output / error messages
 *
 * This class should stay "thin" - it shouldn't contain business logic,
 * just argument parsing and wiring things together.
 */
public class Main {

    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            return;
        }

        String command = args[0];

        TaskStore store = new TaskStore();
        try {
            store.load();
        } catch (IOException e) {
            System.out.println("Error: could not load tasks.json - " + e.getMessage());
            return;
        }

        try {
            switch (command) {
                case "add":
                    handleAdd(store, args);
                    break;

                case "list":
                    handleList(store, args);
                    break;

                case "update":
                    handleUpdate(store, args);
                    break;

                case "delete":
                    handleDelete(store, args);
                    break;

                case "mark-in-progress":
                    handleMarkStatus(store, args, Task.STATUS_IN_PROGRESS);
                    break;

                case "mark-done":
                    handleMarkStatus(store, args, Task.STATUS_DONE);
                    break;

                default:
                    System.out.println("Unknown command: " + command);
                    printUsage();
            }
        } catch (IOException e) {
            System.out.println("Error: could not save tasks.json - " + e.getMessage());
        }
    }

    /**
     * Handles: task-cli add "Buy groceries"
     * Expects exactly one argument after the command: the description.
     */
    private static void handleAdd(TaskStore store, String[] args) throws IOException {
        if (args.length < 2) {
            System.out.println("Error: missing task description.");
            System.out.println("Usage: task-cli add \"<description>\"");
            return;
        }

        String description = args[1];

        if (description.trim().isEmpty()) {
            System.out.println("Error: task description cannot be empty.");
            return;
        }

        Task task = store.addTask(description);
        System.out.println("Task added successfully (ID: " + task.getId() + ")");
    }

    /**
     * Handles:
     *   task-cli list                -> all tasks
     *   task-cli list done           -> only status == done
     *   task-cli list todo           -> only status == todo
     *   task-cli list in-progress    -> only status == in-progress
     */
    private static void handleList(TaskStore store, String[] args) {
        List<Task> tasks = store.getAllTasks();

        // Optional second argument: a status filter
        String statusFilter = null;
        if (args.length >= 2) {
            statusFilter = args[1];

            if (!isValidStatus(statusFilter)) {
                System.out.println("Error: unknown status '" + statusFilter + "'.");
                System.out.println("Valid options: todo, in-progress, done");
                return;
            }
        }

        List<Task> toPrint;
        if (statusFilter == null) {
            toPrint = tasks;
        } else {
            final String filter = statusFilter;
            toPrint = tasks.stream()
                    .filter(t -> t.getStatus().equals(filter))
                    .collect(java.util.stream.Collectors.toList());
        }

        if (toPrint.isEmpty()) {
            System.out.println("No tasks found" + (statusFilter != null ? " with status '" + statusFilter + "'" : "") + ".");
            return;
        }

        for (Task t : toPrint) {
            printTask(t);
        }
    }

    /** Checks whether a given status string is one of our three valid statuses. */
    private static boolean isValidStatus(String status) {
        return status.equals(Task.STATUS_TODO)
                || status.equals(Task.STATUS_IN_PROGRESS)
                || status.equals(Task.STATUS_DONE);
    }

    /** Prints a single task in a readable, one-block format. */
    private static void printTask(Task t) {
        System.out.println("[" + t.getId() + "] " + t.getDescription());
        System.out.println("    status:  " + t.getStatus());
        System.out.println("    created: " + t.getCreatedAt());
        System.out.println("    updated: " + t.getUpdatedAt());
        System.out.println();
    }

    /**
     * Handles: task-cli update <id> "<new description>"
     */
    private static void handleUpdate(TaskStore store, String[] args) throws IOException {
        if (args.length < 3) {
            System.out.println("Error: missing arguments.");
            System.out.println("Usage: task-cli update <id> \"<new description>\"");
            return;
        }

        Integer id = parseTaskId(args[1]);
        if (id == null) {
            return; // parseTaskId already printed the error
        }

        String newDescription = args[2];
        if (newDescription.trim().isEmpty()) {
            System.out.println("Error: task description cannot be empty.");
            return;
        }

        boolean updated = store.updateTask(id, newDescription);
        if (updated) {
            System.out.println("Task " + id + " updated successfully.");
        } else {
            System.out.println("Error: no task found with ID " + id + ".");
        }
    }

    /**
     * Handles: task-cli delete <id>
     */
    private static void handleDelete(TaskStore store, String[] args) throws IOException {
        if (args.length < 2) {
            System.out.println("Error: missing task ID.");
            System.out.println("Usage: task-cli delete <id>");
            return;
        }

        Integer id = parseTaskId(args[1]);
        if (id == null) {
            return; // parseTaskId already printed the error
        }

        boolean deleted = store.deleteTask(id);
        if (deleted) {
            System.out.println("Task " + id + " deleted successfully.");
        } else {
            System.out.println("Error: no task found with ID " + id + ".");
        }
    }

    /**
     * Shared handler for: task-cli mark-in-progress <id>
     *                 and task-cli mark-done <id>
     * Both commands share the same logic - only the target status differs,
     * which the caller passes in.
     */
    private static void handleMarkStatus(TaskStore store, String[] args, String newStatus) throws IOException {
        if (args.length < 2) {
            System.out.println("Error: missing task ID.");
            System.out.println("Usage: task-cli mark-" + newStatus + " <id>");
            return;
        }

        Integer id = parseTaskId(args[1]);
        if (id == null) {
            return; // parseTaskId already printed the error
        }

        boolean updated = store.markStatus(id, newStatus);
        if (updated) {
            System.out.println("Task " + id + " marked as " + newStatus + ".");
        } else {
            System.out.println("Error: no task found with ID " + id + ".");
        }
    }

    /**
     * Parses a string into a task id (int). Prints a friendly error and
     * returns null if the string isn't a valid integer, so callers can
     * just check for null rather than handling NumberFormatException themselves.
     */
    private static Integer parseTaskId(String value) {
        int id;
        try {
            id = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            System.out.println("Error: '" + value + "' is not a valid task ID (must be a whole number).");
            return null;
        }

        if (id <= 0) {
            System.out.println("Error: '" + value + "' is not a valid task ID (must be a positive number).");
            return null;
        }

        return id;
    }

    private static void printUsage() {
        System.out.println("Task Tracker CLI - usage:");
        System.out.println("  task-cli add \"<description>\"");
        System.out.println("  task-cli list");
        System.out.println("  task-cli list <todo|in-progress|done>");
        System.out.println("  task-cli update <id> \"<new description>\"");
        System.out.println("  task-cli delete <id>");
        System.out.println("  task-cli mark-in-progress <id>");
        System.out.println("  task-cli mark-done <id>");
    }
}