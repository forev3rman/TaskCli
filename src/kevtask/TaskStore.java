package kevtask;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

/**
 * Owns all interaction with tasks.json on disk, and all CRUD operations
 * on the in-memory list of tasks. This is the only class that knows
 * where the file lives or how to read/write it - callers (the CLI)
 * just ask for tasks by id, or ask to add/update/delete/mark.
 */
public class TaskStore {

    private static final String FILE_NAME = "tasks.json";
    private final Path filePath;

    private List<Task> tasks;

    public TaskStore() {
        this.filePath = Paths.get(FILE_NAME);
    }

    // ---------------------------------------------------------------
    // Loading / Saving
    // ---------------------------------------------------------------

    /**
     * Loads tasks from tasks.json into memory. If the file doesn't exist,
     * creates it with an empty array first. Should be called once at
     * the start of the program before doing anything else.
     */
    public void load() throws IOException {
        if (!Files.exists(filePath)) {
            // File doesn't exist yet - create it with an empty JSON array
            Files.writeString(filePath, "[]", StandardCharsets.UTF_8);
        }

        String content = Files.readString(filePath, StandardCharsets.UTF_8);

        try {
            this.tasks = JsonUtil.fromJson(content);
        } catch (IllegalArgumentException e) {
            // The file exists but isn't valid JSON (e.g. user edited it by hand
            // and broke it). Rather than crash, we surface a clear error.
            throw new IOException(
                "tasks.json is corrupted or not valid JSON. " +
                "Please fix or delete it and try again. Details: " + e.getMessage()
            );
        }
    }

    /** Writes the current in-memory task list back to tasks.json. */
    private void save() throws IOException {
        String json = JsonUtil.toJson(tasks);
        Files.writeString(filePath, json, StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------
    // Read operations
    // ---------------------------------------------------------------

    public List<Task> getAllTasks() {
        return tasks;
    }

    /** Finds a task by id. Returns empty if no task has that id. */
    public Optional<Task> findById(int id) {
        return tasks.stream()
                .filter(t -> t.getId() == id)
                .findFirst();
    }

    // ---------------------------------------------------------------
    // Write operations (each one saves to disk immediately)
    // ---------------------------------------------------------------

    /** Creates a new task with the next available id, saves, and returns it. */
    public Task addTask(String description) throws IOException {
        int nextId = getNextId();
        Task task = new Task(nextId, description);
        tasks.add(task);
        save();
        return task;
    }

    /**
     * Updates the description of the task with the given id.
     * Returns true if the task was found and updated, false otherwise.
     */
    public boolean updateTask(int id, String newDescription) throws IOException {
        Optional<Task> found = findById(id);
        if (found.isEmpty()) {
            return false;
        }
        found.get().setDescription(newDescription);
        save();
        return true;
    }

    /**
     * Deletes the task with the given id.
     * Returns true if a task was found and removed, false otherwise.
     */
    public boolean deleteTask(int id) throws IOException {
        boolean removed = tasks.removeIf(t -> t.getId() == id);
        if (removed) {
            save();
        }
        return removed;
    }

    /**
     * Sets the status of the task with the given id (e.g. "in-progress", "done").
     * Returns true if the task was found and updated, false otherwise.
     */
    public boolean markStatus(int id, String status) throws IOException {
        Optional<Task> found = findById(id);
        if (found.isEmpty()) {
            return false;
        }
        found.get().setStatus(status);
        save();
        return true;
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /** Determines the next id to assign: (highest existing id) + 1, or 1 if empty. */
    private int getNextId() {
        return tasks.stream()
                .mapToInt(Task::getId)
                .max()
                .orElse(0) + 1;
    }
}