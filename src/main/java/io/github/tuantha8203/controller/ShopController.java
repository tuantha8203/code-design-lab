package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.ShopException;

import java.util.Map;

// Cửa vào của dòng lệnh: chọn nhóm lệnh theo từ đầu tiên, và đổi lỗi thành chuỗi
public class ShopController {

    private static final System.Logger LOG = System.getLogger(ShopController.class.getName());

    private final Map<String, CommandGroup> groups;

    // Khóa là từ đầu tiên của lệnh
    public ShopController(Map<String, CommandGroup> groups) {
        this.groups = Map.copyOf(groups);
    }

    // Nơi duy nhất đổi lỗi thành chuỗi cho khách
    public String handle(String command) {
        try {
            String[] parts = command.split(" ");
            CommandGroup group = groups.get(parts[0]);
            return group == null ? CommandGroup.UNKNOWN_COMMAND : group.run(parts);
        } catch (ShopException e) {
            return "ERROR " + e.code();
        } catch (RuntimeException e) {
            // Lỗi hạ tầng (RepositoryException) hoặc bug. Khách không cần biết chi tiết, nhưng log phải có
            LOG.log(System.Logger.Level.ERROR, "Lỗi ngoài dự kiến khi chạy lệnh: " + command, e);
            return "ERROR INTERNAL_ERROR";
        }
    }
}
