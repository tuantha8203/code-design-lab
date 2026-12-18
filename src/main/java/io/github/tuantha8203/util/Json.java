package io.github.tuantha8203.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 * Viết và đọc JSON tối giản, vì dự án không dùng thư viện JSON.
 * Chỉ đọc object phẳng, giá trị là chuỗi, số nguyên hoặc mảng chuỗi. Gặp thứ khác thì ném IllegalArgumentException.
 */
public final class Json {

    private final String text;
    private int position = 0;

    private Json(String text) {
        this.text = text;
    }

    // Shop "Hoa Mai" → "Shop \"Hoa Mai\""
    public static String quote(String value) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c < ' ') {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    // Giá trị trả về là String, Long hoặc List<String>
    public static Map<String, Object> parseObject(String text) {
        Json json = new Json(text);
        Map<String, Object> result = json.readObject();
        json.skipSpaces();
        if (json.position != text.length()) {
            throw json.error();
        }
        return result;
    }

    private Map<String, Object> readObject() {
        Map<String, Object> result = new LinkedHashMap<>();
        expect('{');
        if (accept('}')) {
            return result;
        }
        do {
            String key = readString();
            expect(':');
            result.put(key, readValue());
        } while (accept(','));
        expect('}');
        return result;
    }

    private Object readValue() {
        if (accept('[')) {
            return readStringsUntilBracket();
        }
        return peek() == '"' ? readString() : readLong();
    }

    private List<String> readStringsUntilBracket() {
        List<String> items = new ArrayList<>();
        if (accept(']')) {
            return items;
        }
        do {
            items.add(readString());
        } while (accept(','));
        expect(']');
        return items;
    }

    private Long readLong() {
        int start = position;
        if (peek() == '-') {
            position++;
        }
        while (position < text.length() && text.charAt(position) >= '0' && text.charAt(position) <= '9') {
            position++;
        }
        // NumberFormatException cũng là IllegalArgumentException
        return Long.parseLong(text.substring(start, position));
    }

    private String readString() {
        expect('"');
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = next();
            if (c == '"') {
                return sb.toString();
            }
            sb.append(c == '\\' ? readEscaped() : c);
        }
    }

    private char readEscaped() {
        char c = next();
        return switch (c) {
            case '"', '\\', '/' -> c;
            case 'n' -> '\n';
            case 't' -> '\t';
            case 'r' -> '\r';
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'u' -> (char) Integer.parseInt("" + next() + next() + next() + next(), 16);
            default -> throw error();
        };
    }

    private char next() {
        if (position >= text.length()) {
            throw error();
        }
        return text.charAt(position++);
    }

    private char peek() {
        skipSpaces();
        if (position >= text.length()) {
            throw error();
        }
        return text.charAt(position);
    }

    private boolean accept(char wanted) {
        if (peek() != wanted) {
            return false;
        }
        position++;
        return true;
    }

    private void expect(char wanted) {
        if (!accept(wanted)) {
            throw error();
        }
    }

    private void skipSpaces() {
        while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
            position++;
        }
    }

    private IllegalArgumentException error() {
        return new IllegalArgumentException("JSON sai ở vị trí " + position);
    }
}
