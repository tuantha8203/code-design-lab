package io.github.tuantha8203.controller;

import io.github.tuantha8203.service.PriceService;
import io.github.tuantha8203.service.UndoHistory;

import java.util.Arrays;
import java.util.List;

public class PriceCommands implements CommandGroup {

    private final PriceService priceService;
    private final UndoHistory history;

    public PriceCommands(PriceService priceService, UndoHistory history) {
        this.priceService = priceService;
        this.history = history;
    }

    @Override
    public String run(String[] parts) {
        if (parts[1].equals("set")) {
            long price = Long.parseLong(parts[3]);
            priceService.setPrice(parts[2], price);
            return "OK price " + parts[2] + " " + price;
        }
        if (parts[1].equals("discount")) {
            int percent = Integer.parseInt(parts[2]);
            List<String> skus = Arrays.asList(parts).subList(3, parts.length);
            int count = skus.equals(List.of("all")) ? priceService.discountAll(percent) : priceService.discount(percent, skus);
            return "OK price discount " + percent + "% " + count + " products";
        }
        if (parts[1].equals("undo")) {
            return "OK undo " + history.undo();
        }
        if (parts[1].equals("redo")) {
            return "OK redo " + history.redo();
        }
        return UNKNOWN_COMMAND;
    }
}
