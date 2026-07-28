package kevtask;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a single task in the tracker.
 * This is a plain data model - it has no idea how it's stored (JSON, file, etc).
 * That responsibility belongs to TaskStore / JsonUtil.
 */
public class Task {

    // Allowed status values - kept as constants so we don't scatter "magic strings"
    public static final String STATUS_TODO = "todo";
    public static final String STATUS_IN_PROGRESS = "in-progress";
    public static final String STATUS_DONE = "done";

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private int id;
    private String description;
    private String status;
    private String createdAt;
    private String updatedAt;

    /**
     * Constructor used when creating a brand-new task.
     * Sets createdAt and updatedAt to "now", and status to "todo".
     */
    public Task(int id, String description) {
        this.id = id;
        this.description = description;
        this.status = STATUS_TODO;
        String now = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Constructor used when rebuilding a Task from data already in the JSON file
     * (i.e. we already know all the fields, including timestamps).
     */
    public Task(int id, String description, String status, String createdAt, String updatedAt) {
        this.id = id;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // --- Getters ---

    public int getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    // --- Mutators (each one refreshes updatedAt automatically) ---

    public void setDescription(String description) {
        this.description = description;
        touchUpdatedAt();
    }

    public void setStatus(String status) {
        this.status = status;
        touchUpdatedAt();
    }

    private void touchUpdatedAt() {
        this.updatedAt = LocalDateTime.now().format(TIMESTAMP_FORMAT);
    }

    @Override
    public String toString() {
        return "Task{" +
                "id=" + id +
                ", description='" + description + '\'' +
                ", status='" + status + '\'' +
                ", createdAt='" + createdAt + '\'' +
                ", updatedAt='" + updatedAt + '\'' +
                '}';
    }
}