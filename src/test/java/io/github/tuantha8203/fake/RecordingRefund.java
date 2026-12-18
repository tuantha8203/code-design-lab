package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentResult;
import io.github.tuantha8203.service.Refundable;

import java.util.ArrayList;
import java.util.List;

// Nhớ lại các lần bị gọi, và trả lời theo ý của test
public class RecordingRefund implements Refundable {

    public record Call(String refundRef, Money amount) {
    }

    public final List<Call> calls = new ArrayList<>();
    private final String name;
    private List<PaymentResult> answers = List.of(PaymentResult.OK);

    public RecordingRefund(String name) {
        this.name = name;
    }

    // Trả lời lần lượt từng kết quả, hết thì lặp lại kết quả cuối. Gọi trước lần refund đầu tiên
    public RecordingRefund willAnswer(PaymentResult... answers) {
        this.answers = List.of(answers);
        return this;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public PaymentResult refund(String refundRef, Money amount) {
        calls.add(new Call(refundRef, amount));
        return answers.get(Math.min(calls.size(), answers.size()) - 1);
    }
}
