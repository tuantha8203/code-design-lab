package io.github.tuantha8203.infra;

import io.github.tuantha8203.fake.RecordingNotifier;
import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.OrderEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.github.tuantha8203.builder.OrderBuilder.anOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Log và thử lại quanh một kênh báo tin (CR8)
class NotifierDecoratorsTest {

    private static final OrderEvent PLACED = new OrderEvent.OrderPlaced(anOrder().by("alice").build().withId(7));

    private final RecordingNotifier channel = new RecordingNotifier();
    private final CallLog log = new CallLog();

    @Test
    @DisplayName("Lỗi tạm thời thì gửi lại, mỗi lần thử một dòng log")
    void retriesAndLogsEveryAttempt() {
        channel.willAnswer(false, true);

        assertTrue(new RetryingNotifier(new LoggingNotifier(channel, "SMS", log)).send(PLACED));

        assertEquals("SMS confirm alice order=7 attempt=1 DOWN\nSMS confirm alice order=7 attempt=2 OK", log.show());
    }

    @Test
    @DisplayName("Tối đa 3 lần, rồi báo là chưa gửi được")
    void givesUpAfterThreeAttempts() {
        channel.willAnswer(false, false, false, true);

        assertFalse(new RetryingNotifier(channel).send(PLACED));
        assertEquals(3, channel.calls.size());
    }
}
