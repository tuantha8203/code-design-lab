package io.github.tuantha8203.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/*
 * P13: ba cách lưu "vừa làm gì" để hoàn tác. Mỗi cách được viết cho việc đổi giá trước, rồi thêm yêu cầu
 * "undo cả product limit" để xem phải sửa những gì. Phần in mô tả và kiểm tra lỗi được bỏ bớt cho gọn.
 */
class UndoStylesTest {

    // Đứng thay cho ProductRepository
    private final Map<String, Long> prices = new HashMap<>(Map.of("SKU1", 99999L, "SKU2", 400000L));
    private final Map<String, Integer> limits = new HashMap<>(Map.of("SKU1", 0));

    // ===== CÁCH 1: RECORD GIỮ GIÁ TRƯỚC VÀ GIÁ SAU =====

    record PriceStep(Map<String, Long> before, Map<String, Long> after) {
    }

    class PriceStepHistory {

        private final Deque<PriceStep> undoStack = new ArrayDeque<>();
        private final Deque<PriceStep> redoStack = new ArrayDeque<>();

        void run(PriceStep step) {
            prices.putAll(step.after());
            undoStack.push(step);
            redoStack.clear();
        }

        void undo() {
            PriceStep step = undoStack.pop();
            prices.putAll(step.before());
            redoStack.push(step);
        }

        void redo() {
            PriceStep step = redoStack.pop();
            prices.putAll(step.after());
            undoStack.push(step);
        }
    }

    // ===== CÁCH 1, THÊM LIMIT: record có thêm field cho từng loại, lịch sử phải ghi cả hai =====

    record MixedStep(Map<String, Long> pricesBefore, Map<String, Long> pricesAfter, Map<String, Integer> limitsBefore, Map<String, Integer> limitsAfter) {
    }

    class MixedStepHistory {

        private final Deque<MixedStep> undoStack = new ArrayDeque<>();
        private final Deque<MixedStep> redoStack = new ArrayDeque<>();

        void run(MixedStep step) {
            prices.putAll(step.pricesAfter());
            limits.putAll(step.limitsAfter());
            undoStack.push(step);
            redoStack.clear();
        }

        void undo() {
            MixedStep step = undoStack.pop();
            prices.putAll(step.pricesBefore());
            limits.putAll(step.limitsBefore());
            redoStack.push(step);
        }

        void redo() {
            MixedStep step = redoStack.pop();
            prices.putAll(step.pricesAfter());
            limits.putAll(step.limitsAfter());
            undoStack.push(step);
        }
    }

    // ===== CÁCH 2: INTERFACE COMMAND =====

    interface Command {

        void execute();

        void undo();
    }

    static class CommandHistory {

        private final Deque<Command> undoStack = new ArrayDeque<>();
        private final Deque<Command> redoStack = new ArrayDeque<>();

        void run(Command command) {
            command.execute();
            undoStack.push(command);
            redoStack.clear();
        }

        void undo() {
            Command command = undoStack.pop();
            command.undo();
            redoStack.push(command);
        }

        void redo() {
            Command command = redoStack.pop();
            command.execute();
            undoStack.push(command);
        }
    }

    class ChangePrices implements Command {

        private final Map<String, Long> before;
        private final Map<String, Long> after;

        ChangePrices(Map<String, Long> before, Map<String, Long> after) {
            this.before = before;
            this.after = after;
        }

        @Override
        public void execute() {
            prices.putAll(after);
        }

        @Override
        public void undo() {
            prices.putAll(before);
        }
    }

    // ===== CÁCH 2, THÊM LIMIT: một class mới, lịch sử không đổi =====

    class ChangeLimit implements Command {

        private final String sku;
        private final int before;
        private final int after;

        ChangeLimit(String sku, int before, int after) {
            this.sku = sku;
            this.before = before;
            this.after = after;
        }

        @Override
        public void execute() {
            limits.put(sku, after);
        }

        @Override
        public void undo() {
            limits.put(sku, before);
        }
    }

    // ===== CÁCH 3: RECORD GIỮ HAI HÀM. Vẫn là Command, nhưng không cần interface và class cho từng loại =====

    record Step(Runnable execute, Runnable undo) {
    }

    static class StepHistory {

        private final Deque<Step> undoStack = new ArrayDeque<>();
        private final Deque<Step> redoStack = new ArrayDeque<>();

        void run(Step step) {
            step.execute().run();
            undoStack.push(step);
            redoStack.clear();
        }

        void undo() {
            Step step = undoStack.pop();
            step.undo().run();
            redoStack.push(step);
        }

        void redo() {
            Step step = redoStack.pop();
            step.execute().run();
            undoStack.push(step);
        }
    }

    private Step changePrices(Map<String, Long> before, Map<String, Long> after) {
        return new Step(() -> prices.putAll(after), () -> prices.putAll(before));
    }

    // ===== CÁCH 3, THÊM LIMIT: một hàm mới, lịch sử không đổi =====

    private Step changeLimit(String sku, int before, int after) {
        return new Step(() -> limits.put(sku, after), () -> limits.put(sku, before));
    }

    // ===== HẾT =====

    private static final Map<String, Long> OLD = Map.of("SKU1", 99999L, "SKU2", 400000L);
    private static final Map<String, Long> SALE = Map.of("SKU1", 89999L, "SKU2", 360000L);

    // Giảm cả lô, undo về đúng giá cũ (99999, không phải 89999 / 0,9), rồi redo
    private void assertUndoThenRedo(Runnable undo, Runnable redo) {
        assertEquals(SALE, prices);
        undo.run();
        assertEquals(OLD, prices);
        redo.run();
        assertEquals(SALE, prices);
    }

    // Đổi giá rồi đổi limit: undo lần đầu chỉ trả limit, undo lần hai mới trả giá
    private void assertUndoesNewestFirst(Runnable undo) {
        assertEquals(3, limits.get("SKU1"));
        undo.run();
        assertEquals(0, limits.get("SKU1"));
        assertEquals(SALE, prices);
        undo.run();
        assertEquals(OLD, prices);
    }

    @Test
    @DisplayName("Cách 1: record giữ giá trước và giá sau")
    void dataSteps() {
        PriceStepHistory history = new PriceStepHistory();
        history.run(new PriceStep(OLD, SALE));
        assertUndoThenRedo(history::undo, history::redo);
    }

    @Test
    @DisplayName("Cách 1 thêm limit: mỗi bước mang theo hai map rỗng của loại kia")
    void dataStepsWithLimit() {
        MixedStepHistory history = new MixedStepHistory();
        history.run(new MixedStep(OLD, SALE, Map.of(), Map.of()));
        history.run(new MixedStep(Map.of(), Map.of(), Map.of("SKU1", 0), Map.of("SKU1", 3)));
        assertUndoesNewestFirst(history::undo);
    }

    @Test
    @DisplayName("Cách 2: interface Command")
    void commands() {
        CommandHistory history = new CommandHistory();
        history.run(new ChangePrices(OLD, SALE));
        assertUndoThenRedo(history::undo, history::redo);
    }

    @Test
    @DisplayName("Cách 2 thêm limit")
    void commandsWithLimit() {
        CommandHistory history = new CommandHistory();
        history.run(new ChangePrices(OLD, SALE));
        history.run(new ChangeLimit("SKU1", 0, 3));
        assertUndoesNewestFirst(history::undo);
    }

    @Test
    @DisplayName("Cách 3: record giữ hai hàm")
    void functions() {
        StepHistory history = new StepHistory();
        history.run(changePrices(OLD, SALE));
        assertUndoThenRedo(history::undo, history::redo);
    }

    @Test
    @DisplayName("Cách 3 thêm limit")
    void functionsWithLimit() {
        StepHistory history = new StepHistory();
        history.run(changePrices(OLD, SALE));
        history.run(changeLimit("SKU1", 0, 3));
        assertUndoesNewestFirst(history::undo);
    }
}
