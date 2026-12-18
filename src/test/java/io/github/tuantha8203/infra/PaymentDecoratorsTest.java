package io.github.tuantha8203.infra;

import io.github.tuantha8203.fake.RecordingPaymentGateway;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.PaymentGateway;
import io.github.tuantha8203.service.PaymentGatewayContract;
import io.github.tuantha8203.service.PaymentResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.tuantha8203.service.PaymentResult.DECLINED;
import static io.github.tuantha8203.service.PaymentResult.DOWN;
import static io.github.tuantha8203.service.PaymentResult.OK;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Các lớp bọc cũng là PaymentGateway, nên phải giữ đúng hợp đồng (S3), rồi mới tới phần thêm của riêng nó (P5)
class PaymentDecoratorsTest {

    private static final Money AMOUNT = new Money(330000);

    private final RecordingPaymentGateway gateway = new RecordingPaymentGateway("test");
    private final CallLog log = new CallLog();

    @Nested
    @DisplayName("LoggingPaymentGateway giữ hợp đồng")
    class LoggingContract extends PaymentGatewayContract {
        @Override
        protected PaymentGateway gateway(PaymentResult answer) {
            return new LoggingPaymentGateway(gateway.willAnswer(answer), log);
        }
    }

    @Nested
    @DisplayName("RetryingPaymentGateway giữ hợp đồng")
    class RetryingContract extends PaymentGatewayContract {
        @Override
        protected PaymentGateway gateway(PaymentResult answer) {
            return new RetryingPaymentGateway(gateway.willAnswer(answer));
        }
    }

    @Nested
    @DisplayName("Thử lại")
    class Retrying {

        private void assertCalls(int expectedCalls, PaymentResult expected, PaymentResult... answers) {
            gateway.willAnswer(answers);
            assertEquals(expected, new RetryingPaymentGateway(gateway).charge("PAY-1", AMOUNT));
            assertEquals(expectedCalls, gateway.charged.size());
        }

        @Test
        @DisplayName("Lỗi tạm thời thì gọi lại, vẫn cùng mã tham chiếu")
        void retriesWithTheSameRef() {
            assertCalls(3, OK, DOWN, DOWN, OK);
            assertEquals(List.of("PAY-1", "PAY-1", "PAY-1"), gateway.paymentRefs);
        }

        @Test
        @DisplayName("Tối đa 3 lần")
        void givesUpAfterThreeAttempts() {
            assertCalls(3, DOWN, DOWN, DOWN, DOWN, OK);
        }

        @Test
        @DisplayName("Bị từ chối thì dừng ngay")
        void doesNotRetryDeclined() {
            assertCalls(1, DECLINED, DECLINED, OK);
        }

        @Test
        @DisplayName("Lỗi tạm thời rồi bị từ chối thì cũng dừng")
        void stopsWhenDeclinedAfterDown() {
            assertCalls(2, DECLINED, DOWN, DECLINED, OK);
        }
    }

    @Nested
    @DisplayName("Thứ tự bọc")
    class Order {

        @Test
        @DisplayName("Log nằm trong: mỗi lần thử một dòng (cách CR8 cần)")
        void loggingInsideSeesEveryAttempt() {
            gateway.willAnswer(DOWN, DOWN, OK);
            new RetryingPaymentGateway(new LoggingPaymentGateway(gateway, log)).charge("PAY-1", AMOUNT);

            assertEquals(String.join("\n",
                    "PAY test amount=330000 attempt=1 DOWN",
                    "PAY test amount=330000 attempt=2 DOWN",
                    "PAY test amount=330000 attempt=3 OK"), log.show());
        }

        @Test
        @DisplayName("Log nằm ngoài: chỉ thấy kết quả cuối cùng")
        void loggingOutsideSeesOnlyTheFinalResult() {
            gateway.willAnswer(DOWN, DOWN, OK);
            new LoggingPaymentGateway(new RetryingPaymentGateway(gateway), log).charge("PAY-1", AMOUNT);

            assertEquals("PAY test amount=330000 attempt=1 OK", log.show());
        }

        @Test
        @DisplayName("Lần thanh toán sau đếm lại từ 1")
        void newPaymentStartsAtAttemptOne() {
            PaymentGateway logging = new LoggingPaymentGateway(gateway, log);
            logging.charge("PAY-1", AMOUNT);
            logging.charge("PAY-2", AMOUNT);

            assertEquals("PAY test amount=330000 attempt=1 OK\nPAY test amount=330000 attempt=1 OK", log.show());
        }
    }
}
