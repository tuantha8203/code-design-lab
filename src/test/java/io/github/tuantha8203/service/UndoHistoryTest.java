package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.ShopException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UndoHistoryTest {

    private final List<String> log = new ArrayList<>();
    private final UndoHistory history = new UndoHistory();

    private UndoHistory.Step step(String name) {
        return new UndoHistory.Step(name, () -> log.add("làm " + name), () -> log.add("bỏ " + name));
    }

    @Test
    @DisplayName("Undo từ bước mới nhất, redo theo chiều ngược lại")
    void undoNewestFirst() {
        history.run(step("A"));
        history.run(step("B"));

        assertEquals("B", history.undo());
        assertEquals("A", history.undo());
        assertEquals("A", history.redo());
        assertEquals(List.of("làm A", "làm B", "bỏ B", "bỏ A", "làm A"), log);
    }

    @Test
    @DisplayName("Thao tác bị lỗi thì không vào lịch sử, và không xóa danh sách redo")
    void failedStepIsNotRecorded() {
        history.run(step("A"));
        history.undo();
        UndoHistory.Step broken = new UndoHistory.Step("hỏng", () -> {
            throw new IllegalStateException();
        }, () -> log.add("không được chạy"));

        assertThrows(IllegalStateException.class, () -> history.run(broken));

        assertEquals(ErrorCode.NOTHING_TO_UNDO, assertThrows(ShopException.class, history::undo).code());
        assertEquals("A", history.redo());
    }

    @Test
    @DisplayName("Undo bị lỗi thì bước đó vẫn còn, để thử lại được")
    void failedUndoKeepsTheStep() {
        List<String> attempts = new ArrayList<>();
        history.run(new UndoHistory.Step("A", () -> { }, () -> {
            attempts.add("thử");
            if (attempts.size() == 1) {
                throw new IllegalStateException();
            }
        }));

        assertThrows(IllegalStateException.class, history::undo);
        assertEquals("A", history.undo());
    }
}
