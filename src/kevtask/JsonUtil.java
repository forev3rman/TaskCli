package kevtask;

import java.util.ArrayList;
import java.util.List;

/**
 * A minimal, hand-rolled JSON reader/writer.
 *
 * This is NOT a general-purpose JSON library - it only knows how to
 * serialize/parse a JSON array of task objects with exactly the fields
 * our Task class has (id, description, status, createdAt, updatedAt).
 *
 * We're writing this ourselves (instead of using Gson/Jackson) because
 * the project constraints forbid external libraries, and because it's
 * a great way to understand what those libraries do under the hood.
 */
public class JsonUtil {

    // ---------------------------------------------------------------
    // WRITING: List<Task> -> JSON string
    // ---------------------------------------------------------------

    /**
     * Converts a list of tasks into a pretty-printed JSON array string.
     * Example output:
     * [
     *   {
     *     "id": 1,
     *     "description": "Buy groceries",
     *     "status": "todo",
     *     "createdAt": "2026-07-27T10:00:00",
     *     "updatedAt": "2026-07-27T10:00:00"
     *   }
     * ]
     */
    public static String toJson(List<Task> tasks) {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");

        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            sb.append("  {\n");
            sb.append("    \"id\": ").append(t.getId()).append(",\n");
            sb.append("    \"description\": ").append(escape(t.getDescription())).append(",\n");
            sb.append("    \"status\": ").append(escape(t.getStatus())).append(",\n");
            sb.append("    \"createdAt\": ").append(escape(t.getCreatedAt())).append(",\n");
            sb.append("    \"updatedAt\": ").append(escape(t.getUpdatedAt())).append("\n");
            sb.append("  }");

            // Add a comma after every object except the last one
            if (i < tasks.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }

        sb.append("]");
        return sb.toString();
    }

    /**
     * Wraps a raw string value in quotes and escapes special characters
     * so it stays valid JSON (handles ", \, and newlines).
     */
    private static String escape(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        sb.append('"');
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    // ---------------------------------------------------------------
    // READING: JSON string -> List<Task>
    // ---------------------------------------------------------------

    /**
     * Parses a JSON array (as produced by toJson) back into a List<Task>.
     * If the input is empty/blank, returns an empty list.
     */
    public static List<Task> fromJson(String json) {
        List<Task> tasks = new ArrayList<>();

        if (json == null || json.trim().isEmpty()) {
            return tasks;
        }

        String trimmed = json.trim();
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            throw new IllegalArgumentException("Invalid JSON: expected an array");
        }

        // Strip the outer [ ]
        String inner = trimmed.substring(1, trimmed.length() - 1).trim();
        if (inner.isEmpty()) {
            return tasks; // empty array: []
        }

        // Split into individual { ... } object chunks.
        // We can't just split on "}," because commas/braces can appear
        // inside escaped strings, so we scan character by character
        // and track brace depth + whether we're inside a quoted string.
        List<String> objectChunks = splitTopLevelObjects(inner);

        for (String chunk : objectChunks) {
            tasks.add(parseTaskObject(chunk));
        }

        return tasks;
    }

    /**
     * Splits a string like "{...}, {...}, {...}" into a list of
     * individual "{...}" chunks, respecting nested braces and quotes.
     */
    private static List<String> splitTopLevelObjects(String inner) {
        List<String> chunks = new ArrayList<>();
        int depth = 0;
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < inner.length(); i++) {
            char c = inner.charAt(i);

            if (c == '"' && (i == 0 || inner.charAt(i - 1) != '\\')) {
                inQuotes = !inQuotes;
            }

            if (!inQuotes) {
                if (c == '{') depth++;
                if (c == '}') depth--;
            }

            current.append(c);

            // When we close the outermost brace of an object, that's one full chunk
            if (!inQuotes && depth == 0 && c == '}') {
                chunks.add(current.toString().trim());
                current.setLength(0);
                // skip past the following comma/whitespace, if any
            }
        }

        return chunks;
    }

    /**
     * Parses a single JSON object chunk like:
     * { "id": 1, "description": "Buy groceries", "status": "todo",
     *   "createdAt": "...", "updatedAt": "..." }
     * into a Task.
     */
    private static Task parseTaskObject(String chunk) {
        // Strip outer { }. We find the first '{' and last '}' rather than
        // assuming they're exactly the first/last characters, because a
        // chunk may still have a leftover comma/whitespace from splitting
        // (e.g. ",\n  { ... }") glued onto the front.
        String body = chunk.trim();
        int start = body.indexOf('{');
        int end = body.lastIndexOf('}');
        body = body.substring(start + 1, end);

        int id = 0;
        String description = null;
        String status = null;
        String createdAt = null;
        String updatedAt = null;

        List<String> fields = splitTopLevelFields(body);

        for (String field : fields) {
            int colonIndex = findKeyValueSeparator(field);
            if (colonIndex == -1) continue;

            String key = field.substring(0, colonIndex).trim();
            String value = field.substring(colonIndex + 1).trim();

            key = unquote(key);

            switch (key) {
                case "id":
                    id = Integer.parseInt(value.trim());
                    break;
                case "description":
                    description = unescape(unquote(value));
                    break;
                case "status":
                    status = unescape(unquote(value));
                    break;
                case "createdAt":
                    createdAt = unescape(unquote(value));
                    break;
                case "updatedAt":
                    updatedAt = unescape(unquote(value));
                    break;
                default:
                    // Unknown field - ignore, keeps us forward-compatible
                    break;
            }
        }

        return new Task(id, description, status, createdAt, updatedAt);
    }

    /**
     * Splits the inside of an object ("key": val, "key": val, ...) into
     * individual "key": value fields, respecting quotes so commas inside
     * string values don't cause incorrect splits.
     */
    private static List<String> splitTopLevelFields(String body) {
        List<String> fields = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);

            if (c == '"' && (i == 0 || body.charAt(i - 1) != '\\')) {
                inQuotes = !inQuotes;
            }

            if (!inQuotes && c == ',') {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) {
            fields.add(current.toString().trim());
        }

        return fields;
    }

    /**
     * Finds the ':' that separates a field's key from its value,
     * ignoring any ':' that might appear inside the quoted key.
     */
    private static int findKeyValueSeparator(String field) {
        boolean inQuotes = false;
        for (int i = 0; i < field.length(); i++) {
            char c = field.charAt(i);
            if (c == '"' && (i == 0 || field.charAt(i - 1) != '\\')) {
                inQuotes = !inQuotes;
            }
            if (!inQuotes && c == ':') {
                return i;
            }
        }
        return -1;
    }

    /** Removes surrounding double quotes from a string, if present. */
    private static String unquote(String value) {
        String v = value.trim();
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
            return v.substring(1, v.length() - 1);
        }
        return v;
    }

    /** Reverses the escaping done in escape() - e.g. turns \n back into a real newline. */
    private static String unescape(String value) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
                char next = value.charAt(i + 1);
                switch (next) {
                    case '"':
                        sb.append('"');
                        i++;
                        break;
                    case '\\':
                        sb.append('\\');
                        i++;
                        break;
                    case 'n':
                        sb.append('\n');
                        i++;
                        break;
                    case 'r':
                        sb.append('\r');
                        i++;
                        break;
                    case 't':
                        sb.append('\t');
                        i++;
                        break;
                    default:
                        sb.append(c);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}