package io.github.tuantha8203;

import io.github.tuantha8203.config.AppConfig;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.fail;

/*
 * Golden master (NT1). Chạy từng lệnh trong golden/scenario.txt qua Main.handle, ghi lại lệnh và kết quả
 * thành một bản ghi, rồi so từng byte với golden/scenario.golden.txt.
 *
 * - Chưa có file mẫu: ghi bản ghi ra file mẫu rồi đỏ. Kiểm tra file mẫu bằng tay, chạy lại.
 * - Khác file mẫu: ghi bản ghi thật ra target/golden/scenario.actual.txt, báo dòng khác đầu tiên.
 * - Đổi hành vi có chủ đích: mvn test -Dtest=GoldenMasterTest -Dgolden.update=true, rồi đọc git diff file mẫu.
 *
 * Dùng schema "golden", không đụng schema "test" của MainE2ETest.
 */
class GoldenMasterTest {

    private static final Path SCENARIO = Path.of("src/test/resources/golden/scenario.txt");
    private static final Path GOLDEN = Path.of("src/test/resources/golden/scenario.golden.txt");
    private static final Path ACTUAL = Path.of("target/golden/scenario.actual.txt");

    private static final String DB_URL = AppConfig.dbUrl();
    private static final String GOLDEN_DB_URL = DB_URL + "&currentSchema=golden";

    @Test
    void scenarioMatchesGoldenMaster() throws Exception {
        resetSchema();
        Main app = new Main(GOLDEN_DB_URL);

        // Lấy ngày một lần, để chạy qua nửa đêm không làm lệch hai chiều thay thế
        LocalDate now = LocalDate.now();
        String actual = transcript(app, now.toString(), now.minusDays(1).toString());

        if (Boolean.getBoolean("golden.update")) {
            Files.writeString(GOLDEN, actual, UTF_8);
            return;
        }
        if (Files.notExists(GOLDEN)) {
            Files.writeString(GOLDEN, actual, UTF_8);
            fail("Đã tạo file mẫu " + GOLDEN + ". Kiểm tra bằng tay rồi chạy lại.");
        }

        String expected = normalize(Files.readString(GOLDEN, UTF_8));
        if (!expected.equals(actual)) {
            Files.createDirectories(ACTUAL.getParent());
            Files.writeString(ACTUAL, actual, UTF_8);
            fail(firstDifference(expected, actual));
        }
    }

    /**
     * Chạy kịch bản, trả về bản ghi. Dòng `#` chép nguyên, dòng trống bỏ qua.
     * Ví dụ dòng "checkout an GIAM10" cho ra 3 dòng:
     * "> checkout an GIAM10", "OK order 1 total=299998", rồi một dòng trống.
     */
    private static String transcript(Main app, String today, String yesterday) throws IOException {
        StringBuilder out = new StringBuilder();
        for (String line : normalize(Files.readString(SCENARIO, UTF_8)).split("\n")) {
            String trimmed = line.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.startsWith("#")) {
                out.append(trimmed).append("\n");
                continue;
            }
            String command = trimmed.replace("<TODAY>", today).replace("<YESTERDAY>", yesterday);
            String result = app.handle(command).replace(today, "<TODAY>").replace(yesterday, "<YESTERDAY>");
            out.append("> ").append(trimmed).append("\n").append(result).append("\n\n");
        }
        return out.toString();
    }

    /**
     * Tìm dòng khác đầu tiên, kèm lệnh sinh ra dòng đó.
     * Ví dụ: "dòng 12, lệnh > checkout an GIAM10 / mẫu: OK order 1 total=299998 / thật: OK order 1 total=299997".
     */
    private static String firstDifference(String expected, String actual) {
        String[] e = expected.split("\n", -1);
        String[] a = actual.split("\n", -1);
        String command = "(trước lệnh đầu tiên)";
        for (int i = 0; i < Math.max(e.length, a.length); i++) {
            String expectedLine = i < e.length ? e[i] : "<hết file>";
            String actualLine = i < a.length ? a[i] : "<hết file>";
            if (actualLine.startsWith("> ")) {
                command = actualLine;
            }
            if (!expectedLine.equals(actualLine)) {
                return "Golden master khác ở dòng " + (i + 1) + ", lệnh " + command + "\n" + "  mẫu: " + expectedLine + "\n" + "  thật: " + actualLine + "\n" + "Xem toàn bộ: diff " + GOLDEN + " " + ACTUAL;
            }
        }
        return "Golden master khác nhưng không tìm được dòng khác";
    }

    private static String normalize(String text) {
        return text.replace("\r\n", "\n");
    }

    private static void resetSchema() throws Exception {
        try (Connection connection = DriverManager.getConnection(DB_URL); Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS golden CASCADE");
            statement.execute("CREATE SCHEMA golden");
        }
    }
}