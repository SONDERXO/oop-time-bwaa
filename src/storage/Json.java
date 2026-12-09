package storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** JSON values used by the save format, whose numeric fields are signed integers. */
final class Json {
    private static final Pattern TOKEN = Pattern.compile(
            "\\s*(\\{|\\}|\\[|\\]|,|:|true|false|null|-?(?:0|[1-9][0-9]*)"
            + "|\"(?:[^\"\\\\\\x00-\\x1f]|\\\\(?:[\"\\\\/bfnrt]|u[0-9a-fA-F]{4}))*+\")");
    private static final Pattern ESCAPE = Pattern.compile("\\\\(u[0-9a-fA-F]{4}|.)");

    private final String source;
    private final Matcher matcher;
    private int position;
    private String next;

    private Json(String source) {
        this.source = source;
        matcher = TOKEN.matcher(source);
        advance();
    }

    static Object read(String source) {
        Json parser = new Json(source);
        Object value = parser.value(0);
        if (parser.next != null) throw parser.invalid();
        return value;
    }

    static String write(Object value) {
        if (value == null || value instanceof Integer || value instanceof Boolean) return String.valueOf(value);
        if (value instanceof String string) return quote(string);
        if (value instanceof List<?> list) {
            StringJoiner out = new StringJoiner(",", "[", "]");
            list.forEach(entry -> out.add(write(entry)));
            return out.toString();
        }
        if (value instanceof Map<?, ?> map) {
            StringJoiner out = new StringJoiner(",", "{", "}");
            map.forEach((key, entry) -> out.add(quote((String) key) + ":" + write(entry)));
            return out.toString();
        }
        throw new IllegalArgumentException("Unsupported JSON value.");
    }

    private static String quote(String string) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < string.length(); i++) {
            char ch = string.charAt(i);
            if (ch == '"' || ch == '\\') out.append('\\').append(ch);
            else if (ch < 32 || Character.isSurrogate(ch)) out.append(String.format("\\u%04x", (int) ch));
            else out.append(ch);
        }
        return out.append('"').toString();
    }

    private void advance() {
        matcher.region(position, source.length());
        if (matcher.lookingAt()) {
            next = matcher.group(1);
            position = matcher.end();
        } else if (source.substring(position).isBlank()) {
            next = null;
        } else {
            throw invalid();
        }
    }

    private Object value(int depth) {
        if (next == null || depth >= 32) throw invalid();
        String token = next;
        advance();
        return switch (token) {
            case "{" -> object(depth + 1);
            case "[" -> array(depth + 1);
            case "true" -> true;
            case "false" -> false;
            case "null" -> null;
            default -> token.startsWith("\"") ? unquote(token) : Integer.valueOf(token);
        };
    }

    private Map<String, Object> object(int depth) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (!take("}")) {
            do {
                if (next == null || !next.startsWith("\"")) throw invalid();
                String key = unquote(next);
                if (result.containsKey(key)) throw invalid();
                advance();
                require(":");
                result.put(key, value(depth));
            } while (take(","));
            require("}");
        }
        return result;
    }

    private List<Object> array(int depth) {
        List<Object> result = new ArrayList<>();
        if (!take("]")) {
            do {
                result.add(value(depth));
            } while (take(","));
            require("]");
        }
        return result;
    }

    private boolean take(String token) {
        if (!token.equals(next)) return false;
        advance();
        return true;
    }

    private void require(String token) {
        if (!take(token)) throw invalid();
    }

    private IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid save JSON near character " + position + ".");
    }

    private static String unquote(String token) {
        return ESCAPE.matcher(token.substring(1, token.length() - 1)).replaceAll(match -> {
            String escape = match.group(1);
            String replacement = switch (escape) {
                case "b" -> "\b";
                case "f" -> "\f";
                case "n" -> "\n";
                case "r" -> "\r";
                case "t" -> "\t";
                default -> escape.length() == 1 ? escape
                        : Character.toString((char) Integer.parseInt(escape.substring(1), 16));
            };
            return Matcher.quoteReplacement(replacement);
        });
    }
}
