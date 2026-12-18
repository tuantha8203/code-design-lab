package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentResult;

import java.util.ArrayList;
import java.util.List;

// Nhớ lại các lần bị gọi, và trả lời theo ý của test
public class RecordingPaymentGateway implements PaymentGateway {

    public final List<Money> charged = new ArrayList<>();
    public final List<String> paymentRefs = new ArrayList<>();
    private final String name;
    private List<PaymentResult> answers = List.of(PaymentResult.OK);

    public RecordingPaymentGateway(String name) {
        this.name = name;
    }

    // Trả lời lần lượt từng kết quả, hết thì lặp lại kết quả cuối. Gọi trước lần charge đầu tiên
    public RecordingPaymentGateway willAnswer(PaymentResult... answers) {
        this.answers = List.of(answers);
        return this;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public PaymentResult charge(String paymentRef, Money amount) {
        charged.add(amount);
        paymentRefs.add(paymentRef);
        return answers.get(Math.min(charged.size(), answers.size()) - 1);
    }
}
