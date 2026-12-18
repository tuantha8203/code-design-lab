package io.github.tuantha8203.service;

import io.github.tuantha8203.fake.RecordingNotifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.tuantha8203.builder.OrderBuilder.anOrder;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderEventsTest {

    private static final OrderEvent PLACED = new OrderEvent.OrderPlaced(anOrder().by("alice").build());

    private final List<String> heard = new ArrayList<>();

    @Test
    @DisplayName("Gọi từng người nghe, đúng thứ tự trong danh sách")
    void callsListenersInOrder() {
        new OrderEvents(List.of(event -> heard.add("một"), event -> heard.add("hai"))).publish(PLACED);

        assertEquals(List.of("một", "hai"), heard);
    }

    @Test
    @DisplayName("Một người nghe bị lỗi thì bên phát không hỏng, và người kế tiếp vẫn được gọi")
    void failingListenerDoesNotStopTheOthers() {
        OrderEvents events = new OrderEvents(List.of(
                event -> {
                    throw new IllegalStateException("mất kết nối database");
                },
                new NotificationListener(new RecordingNotifier().willAnswer(false)),
                event -> heard.add("ba")));

        assertDoesNotThrow(() -> events.publish(PLACED));
        assertEquals(List.of("ba"), heard);
    }
}
