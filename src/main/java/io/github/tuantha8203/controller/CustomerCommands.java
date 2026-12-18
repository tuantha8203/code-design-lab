package io.github.tuantha8203.controller;

import io.github.tuantha8203.service.CustomerService;

public class CustomerCommands implements CommandGroup {

    private final CustomerService customerService;

    public CustomerCommands(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Override
    public String run(String[] parts) {
        if (parts[0].equals("customer") && parts[1].equals("block")) {
            customerService.block(parts[2]);
            return "OK customer " + parts[2] + " blocked";
        }
        if (parts[0].equals("customer") && parts[1].equals("unblock")) {
            customerService.unblock(parts[2]);
            return "OK customer " + parts[2] + " unblocked";
        }
        if (parts[0].equals("points") && parts[1].equals("show")) {
            return "points " + parts[2] + " " + customerService.getPoints(parts[2]);
        }
        return UNKNOWN_COMMAND;
    }
}
