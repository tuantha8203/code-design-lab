package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.PriceCut;
import io.github.tuantha8203.service.FlashSaleService;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public class FlashCommands implements CommandGroup {

    private final FlashSaleService flashSaleService;

    public FlashCommands(FlashSaleService flashSaleService) {
        this.flashSaleService = flashSaleService;
    }

    @Override
    public String run(String[] parts) {
        if (parts[1].equals("add")) {
            PriceCut cut = new PriceCut(Integer.parseInt(parts[2]));
            LocalDateTime from = LocalDateTime.parse(parts[3]);
            LocalDateTime to = LocalDateTime.parse(parts[4]);
            List<String> skus = Arrays.asList(parts).subList(5, parts.length);
            int count = skus.equals(List.of("all")) ? flashSaleService.addForAll(cut, from, to) : flashSaleService.add(cut, from, to, skus);
            return "OK flash " + cut.percent() + "% " + count + " products " + from + " " + to;
        }
        return UNKNOWN_COMMAND;
    }
}
