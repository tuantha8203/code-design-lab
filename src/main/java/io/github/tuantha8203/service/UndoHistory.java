package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.ShopException;

import java.util.ArrayDeque;
import java.util.Deque;

// Các thao tác hoàn tác được, mới nhất ở trên cùng. Không biết thao tác đó là gì. Chỉ giữ trong bộ nhớ
public class UndoHistory {

    // undo phải trả lại đúng giá trị đã nhớ từ trước, đừng tính ngược: phép tính có làm tròn thì không ra giá trị cũ
    public record Step(String description, Runnable execute, Runnable undo) {
    }

    private final Deque<Step> undoStack = new ArrayDeque<>();
    private final Deque<Step> redoStack = new ArrayDeque<>();

    // Cả ba hàm đều chạy xong mới đổi lịch sử, để lúc lỗi thì lịch sử còn nguyên
    public void run(Step step) {
        step.execute().run();
        undoStack.push(step);
        redoStack.clear();
    }

    // Trả về mô tả của bước vừa hoàn tác
    public String undo() {
        Step step = top(undoStack, ErrorCode.NOTHING_TO_UNDO);
        step.undo().run();
        redoStack.push(undoStack.pop());
        return step.description();
    }

    // Trả về mô tả của bước vừa làm lại
    public String redo() {
        Step step = top(redoStack, ErrorCode.NOTHING_TO_REDO);
        step.execute().run();
        undoStack.push(redoStack.pop());
        return step.description();
    }

    private static Step top(Deque<Step> stack, ErrorCode whenEmpty) {
        if (stack.isEmpty()) {
            throw new ShopException(whenEmpty);
        }
        return stack.peek();
    }
}
