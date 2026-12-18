package io.github.tuantha8203.fake;

import io.github.tuantha8203.service.Notifier;
import io.github.tuantha8203.service.OrderEvent;

import java.util.ArrayList;
import java.util.List;

// Không gửi gì cả, chỉ ghi lại, và trả lời theo ý của test
public class RecordingNotifier implements Notifier {

    public final List<OrderEvent> calls = new ArrayList<>();
    private List<Boolean> answers = List.of(true);

    // Trả lời lần lượt từng kết quả, hết thì lặp lại kết quả cuối. Gọi trước lần send đầu tiên
    public RecordingNotifier willAnswer(Boolean... answers) {
        this.answers = List.of(answers);
        return this;
    }

    @Override
    public boolean send(OrderEvent event) {
        calls.add(event);
        return answers.get(Math.min(calls.size(), answers.size()) - 1);
    }
}
