package io.github.tuantha8203.controller;

import io.github.tuantha8203.service.CallLog;
import io.github.tuantha8203.service.ProductQueryStats;
import io.github.tuantha8203.service.ShopStatus;
import io.github.tuantha8203.service.SmsSimulator;

// Lệnh cho đội vận hành
public class OperationsCommands implements CommandGroup {

    private final SmsSimulator smsSimulator;
    private final CallLog callLog;
    private final ProductQueryStats productQueryStats;
    private final ShopStatus shopStatus;

    public OperationsCommands(SmsSimulator smsSimulator, CallLog callLog, ProductQueryStats productQueryStats, ShopStatus shopStatus) {
        this.smsSimulator = smsSimulator;
        this.callLog = callLog;
        this.productQueryStats = productQueryStats;
        this.shopStatus = shopStatus;
    }

    @Override
    public String run(String[] parts) {
        if (parts[0].equals("sms") && parts[1].equals("set") && parts[2].equals("down")) {
            int times = Integer.parseInt(parts[3]);
            smsSimulator.setDown(times);
            return "OK sms down " + times;
        }
        if (parts[0].equals("sms") && parts[1].equals("set") && (parts[2].equals("ok") || parts[2].equals("fail"))) {
            smsSimulator.setBroken(parts[2].equals("fail"));
            return "OK sms " + parts[2];
        }
        if (parts[0].equals("log") && parts[1].equals("show")) {
            return callLog.show();
        }
        if (parts[0].equals("stats") && parts[1].equals("product-queries")) {
            return "product-queries " + productQueryStats.count();
        }
        if (parts[0].equals("stats") && parts[1].equals("reset")) {
            productQueryStats.reset();
            return "OK stats reset";
        }
        if (parts[0].equals("shop") && parts[1].equals("maintenance") && (parts[2].equals("on") || parts[2].equals("off"))) {
            shopStatus.setMaintenance(parts[2].equals("on"));
            return "OK maintenance " + parts[2];
        }
        return UNKNOWN_COMMAND;
    }
}
