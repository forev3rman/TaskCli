# Task Tracker CLI

A simple command-line tool to track tasks — what you need to do, what you're
currently working on, and what you've finished. Built in plain Java with no
external libraries or frameworks: all file I/O uses `java.nio.file`, and JSON
reading/writing is hand-rolled from scratch.

## Features

- Add, update, and delete tasks
- Mark a task as `in-progress` or `done`
- List all tasks
- List tasks filtered by status (`todo`, `in-progress`, `done`)
- Tasks are persisted to `tasks.json` in the current directory
- `tasks.json` is created automatically if it doesn't exist

## Requirements

- Java 17+ (developed/tested with JDK 21)
- No external dependencies — pure Java standard library

## Project Structure

```
task-tracker-cli/
├── src/
│   └── main/java/kevtask/
│       ├── Main.java       # CLI entry point - parses args, dispatches commands
│       ├── Task.java       # Task data model
│       ├── TaskStore.java  # Load/save tasks.json, CRUD operations
│       └── JsonUtil.java   # Hand-rolled JSON serialize/parse (no libraries)
├── tasks.json              # Created automatically at runtime
└── README.md
```

## Building & Running

### From the command line

```bash
# Compile
javac -d out src/main/java/kevtask/*.java

# Run (from the directory where you want tasks.json to live)
java -cp out kevtask.Main <command> [arguments]
```

### From Eclipse

1. Right-click `Main.java` → **Run As → Java Application**
2. To pass arguments: **Run → Run Configurations → (select Main) → Arguments tab → Program arguments**
3. `tasks.json` will be created in the project root directory

## Usage

```bash
# Adding a new task
task-cli add "Buy groceries"
# Output: Task added successfully (ID: 1)

# Updating and deleting tasks
task-cli update 1 "Buy groceries and cook dinner"
task-cli delete 1

# Marking a task as in progress or done
task-cli mark-in-progress 1
task-cli mark-done 1

# Listing all tasks
task-cli list

# Listing tasks by status
task-cli list done
task-cli list todo
task-cli list in-progress
```

*(Replace `task-cli` above with `java -cp out kevtask.Main` if running from the command line, e.g. `java -cp out kevtask.Main add "Buy groceries"`.)*

## Task Properties

Each task stored in `tasks.json` has:

| Field | Type | Description |
|---|---|---|
| `id` | number | Unique identifier, auto-incremented |
| `description` | string | Short description of the task |
| `status` | string | One of `todo`, `in-progress`, `done` |
| `createdAt` | string | Timestamp when the task was created |
| `updatedAt` | string | Timestamp when the task was last modified |

Example `tasks.json`:

```json
[
  {
    "id": 1,
    "description": "Buy groceries",
    "status": "todo",
    "createdAt": "2026-07-27T10:00:00",
    "updatedAt": "2026-07-27T10:00:00"
  }
]
```

## Design Notes

- **New task IDs** are assigned as `(highest existing id) + 1`, so deleting a
  task never causes a future task to reuse or collide with an existing ID.
- **JSON parsing** is a small hand-rolled character-scanning parser (see
  `JsonUtil.java`) rather than a library, per the project constraints. It
  supports exactly the structure this app needs (an array of task objects)
  and correctly handles values containing commas, quotes, or newlines.
- **Error handling**: invalid/missing arguments, non-existent task IDs,
  non-numeric IDs, and a corrupted `tasks.json` file are all caught and
  reported with a clear message rather than crashing.

## Known Limitations

- No support for Unicode escape sequences (`\uXXXX`) in the JSON parser —
  not needed for typical task descriptions.
- Single-user, local file storage only (no concurrent access handling).

https://roadmap.sh/projects/task-tracker
