package io.github.tuantha8203.infra;

import io.github.tuantha8203.fake.RecordingRefund;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.PaymentResult;
import io.github.tuantha8203.service.PaymentSimulator;
import io.github.tuantha8203.service.Refundable;
import io.github.tuantha8203.service.RefundableContract;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static io.github.tuantha8203.service.PaymentResult.DECLINED;
import static io.github.tuantha8203.service.PaymentResult.DOWN;
import static io.github.tuantha8203.service.PaymentResult.OK;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Mọi Refundable phải giữ đúng hợp đồng: FakePay, bản giả và hai lớp bọc
class RefundDecoratorsTest {

    private static final Money AMOUNT = new Money(330000);

    private final RecordingRefund gateway = new RecordingRefund("test");
    private final CallLog log = new CallLog();

    @Nested
    @DisplayName("FakePayGateway giữ hợp đồng")
    class FakePayContract extends RefundableContract {
        @Override
        protected Refundable refundable(PaymentResult answer) {
            return new FakePayGateway(new PaymentSimulator() {
                @Override
                public PaymentResult nextResult() {
                    return answer;
                }
            });
        }
    }

    @Nested
    @DisplayName("RecordingRefund giữ hợp đồng")
    class RecordingContract extends RefundableContract {
        @Override
        protected Refundable refundable(PaymentResult answer) {
            return gateway.willAnswer(answer);
        }
    }

    @Nested
    @DisplayName("Hai lớp bọc giữ hợp đồng")
    class DecoratedContract extends RefundableContract {
        @Override
        protected Refundable refundable(PaymentResult answer) {
            return new RetryingRefund(new LoggingRefund(new RecordingRefund("test").willAnswer(answer), log));
        }
    }

    @Test
    @DisplayName("Lỗi tạm thời thì gọi lại, mỗi lần thử một dòng log")
    void retriesAndLogsEveryAttempt() {
        gateway.willAnswer(DOWN, OK);

        assertEquals(OK, new RetryingRefund(new LoggingRefund(gateway, log)).refund("REFUND-1", AMOUNT));

        assertEquals("REFUND test amount=330000 attempt=1 DOWN\nREFUND test amount=330000 attempt=2 OK", log.show());
    }

    @Test
    @DisplayName("Bị từ chối thì dừng ngay")
    void doesNotRetryDeclined() {
        gateway.willAnswer(DECLINED, OK);

        assertEquals(DECLINED, new RetryingRefund(gateway).refund("REFUND-1", AMOUNT));
        assertEquals(1, gateway.calls.size());
    }
}
