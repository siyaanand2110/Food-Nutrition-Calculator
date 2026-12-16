package nutritrack.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small strict JSON reader for USDA responses; avoids adding a runtime dependency. */
public final class SimpleJsonParser {
    private final String input;
    private int position;

    private SimpleJsonParser(String input) {
        this.input = input == null ? "" : input;
    }

    public static Object parse(String input) {
        SimpleJsonParser parser = new SimpleJsonParser(input);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (parser.position != parser.input.length()) parser.fail("Unexpected content after JSON value");
        return value;
    }

    private Object readValue() {
        skipWhitespace();
        if (position >= input.length()) return fail("Unexpected end of JSON");
        char ch = input.charAt(position);
        if (ch == '{') return readObject();
        if (ch == '[') return readArray();
        if (ch == '"') return readString();
        if (ch == 't') return readLiteral("true", Boolean.TRUE);
        if (ch == 'f') return readLiteral("false", Boolean.FALSE);
        if (ch == 'n') return readLiteral("null", null);
        if (ch == '-' || Character.isDigit(ch)) return readNumber();
        return fail("Invalid JSON value");
    }

    private Map<String, Object> readObject() {
        position++;
        Map<String, Object> result = new LinkedHashMap<>();
        skipWhitespace();
        if (take('}')) return result;
        while (true) {
            skipWhitespace();
            if (position >= input.length() || input.charAt(position) != '"') fail("Expected object key");
            String key = readString();
            skipWhitespace();
            if (!take(':')) fail("Expected ':' after object key");
            result.put(key, readValue());
            skipWhitespace();
            if (take('}')) return result;
            if (!take(',')) fail("Expected ',' between object values");
        }
    }

    private List<Object> readArray() {
        position++;
        List<Object> result = new ArrayList<>();
        skipWhitespace();
        if (take(']')) return result;
        while (true) {
            result.add(readValue());
            skipWhitespace();
            if (take(']')) return result;
            if (!take(',')) fail("Expected ',' between array values");
        }
    }

    private String readString() {
        position++;
        StringBuilder result = new StringBuilder();
        while (position < input.length()) {
            char ch = input.charAt(position++);
            if (ch == '"') return result.toString();
            if (ch < 0x20) fail("Control character in JSON string");
            if (ch != '\\') {
                result.append(ch);
                continue;
            }
            if (position >= input.length()) fail("Incomplete JSON escape");
            char escaped = input.charAt(position++);
            switch (escaped) {
                case '"': result.append('"'); break;
                case '\\': result.append('\\'); break;
                case '/': result.append('/'); break;
                case 'b': result.append('\b'); break;
                case 'f': result.append('\f'); break;
                case 'n': result.append('\n'); break;
                case 'r': result.append('\r'); break;
                case 't': result.append('\t'); break;
                case 'u':
                    if (position + 4 > input.length()) fail("Incomplete Unicode escape");
                    try {
                        result.append((char) Integer.parseInt(input.substring(position, position + 4), 16));
                    } catch (NumberFormatException e) {
                        fail("Invalid Unicode escape");
                    }
                    position += 4;
                    break;
                default: fail("Invalid JSON escape");
            }
        }
        return fail("Unterminated JSON string");
    }

    private Object readNumber() {
        int start = position;
        if (take('-') && position >= input.length()) fail("Invalid JSON number");
        if (take('0')) {
            if (position < input.length() && Character.isDigit(input.charAt(position))) fail("Leading zero in JSON number");
        } else {
            readDigits();
        }
        if (take('.')) readDigits();
        if (take('e') || take('E')) {
            if (!take('+')) take('-');
            readDigits();
        }
        try {
            return Double.valueOf(input.substring(start, position));
        } catch (NumberFormatException e) {
            return fail("Invalid JSON number");
        }
    }

    private void readDigits() {
        int start = position;
        while (position < input.length() && Character.isDigit(input.charAt(position))) position++;
        if (start == position) fail("Expected digit in JSON number");
    }

    private Object readLiteral(String literal, Object value) {
        if (!input.startsWith(literal, position)) return fail("Invalid JSON literal");
        position += literal.length();
        return value;
    }

    private boolean take(char expected) {
        if (position < input.length() && input.charAt(position) == expected) {
            position++;
            return true;
        }
        return false;
    }

    private void skipWhitespace() {
        while (position < input.length() && Character.isWhitespace(input.charAt(position))) position++;
    }

    private <T> T fail(String message) {
        throw new IllegalArgumentException(message + " at character " + position);
    }
}
