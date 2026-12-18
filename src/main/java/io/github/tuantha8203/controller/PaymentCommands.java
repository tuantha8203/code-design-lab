package io.github.tuantha8203.controller;

import io.github.tuantha8203.service.PaymentService;
import io.github.tuantha8203.service.PaymentSimulator;

// Chọn cổng thanh toán và giả lập kết quả trả về
public class PaymentCommands implements CommandGroup {

    private final PaymentService paymentService;
    private final PaymentSimulator paymentSimulator;

    public PaymentCommands(PaymentService paymentService, PaymentSimulator paymentSimulator) {
        this.paymentService = paymentService;
        this.paymentSimulator = paymentSimulator;
    }

    @Override
    public String run(String[] parts) {
        if (parts[1].equals("set") && parts[2].equals("down")) {
            int times = Integer.parseInt(parts[3]);
            paymentSimulator.setDown(times);
            return "OK payment down " + times;
        }
        if (parts[1].equals("set")) {
            paymentSimulator.setMode(parts[2]);
            return "OK payment " + parts[2];
        }
        if (parts[1].equals("gateway")) {
            paymentService.selectGateway(parts[2]);
            return "OK payment gateway " + parts[2];
        }
        return UNKNOWN_COMMAND;
    }
}
