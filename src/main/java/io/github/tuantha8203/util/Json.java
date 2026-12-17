package io.github.tuantha8203.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// CR12: viết và đọc JSON tối giản, không dùng thư viện. Chỉ đủ cho object phẳng.
public final class Json {

    // một chuỗi JSON: "..." bên trong có thể có \" và \\
    private static final String STRING = "\"((?:[^\"\\\\]|\\\\.)*)\"";

    private Json() {
    }

    /**
     * Viết một chuỗi ra dạng chuỗi JSON: bọc trong {@code "..."}, escape {@code \} và {@code "}
     * để chuỗi không bị đóng sớm.
     *
     * <p>Ví dụ: khách tên {@code Shop "Hoa Mai"} → {@code "Shop \"Hoa Mai\""}.
     */
    public static String quote(String value) {
        if (value == null) {
            return "null";
        }
        // escape \ trước, rồi mới tới "
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    // body có phải một object {...} không
    public static boolean isObject(String body) {
        String trimmed = body.trim();
        return trimmed.startsWith("{") && trimmed.endsWith("}");
    }

    // giá trị chuỗi của key; không có key hoặc không phải chuỗi thì null
    // ví dụ: readString("{\"sku\":\"SKU1\"}", "sku") → SKU1
    public static String readString(String body, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*" + STRING).matcher(body);
        if (!matcher.find()) {
            return null;
        }
        return unescape(matcher.group(1));
    }

    // giá trị số nguyên của key; không có key, không phải số nguyên, hoặc quá lớn thì null
    // ví dụ: readLong("{\"quantity\":2}", "quantity") → 2
    public static Long readLong(String body, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+)\\s*(?=[,}])").matcher(body);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Long.parseLong(matcher.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // mảng chuỗi của key; không có key thì null
    // ví dụ: readStringArray("{\"coupons\":[\"SALE10\",\"SHIP\"]}", "coupons") → [SALE10, SHIP]
    public static List<String> readStringArray(String body, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(body);
        if (!matcher.find()) {
            return null;
        }
        List<String> result = new ArrayList<>();
        Matcher item = Pattern.compile(STRING).matcher(matcher.group(1));
        while (item.find()) {
            result.add(unescape(item.group(1)));
        }
        return result;
    }

    // \" → "   \\ → \   (chưa xử lý \n, \t, \\u...)
    private static String unescape(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                i++;
                sb.append(text.charAt(i));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}