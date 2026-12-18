package io.github.tuantha8203.controller;

// Một nhóm lệnh có chung từ đầu tiên, ví dụ mọi lệnh "cart ...". Thêm nhóm là thêm một class và một dòng trong Main
public interface CommandGroup {

    String UNKNOWN_COMMAND = "ERROR UNKNOWN_COMMAND";

    // parts là cả câu lệnh đã tách theo dấu cách, kể cả từ đầu tiên. Không có lệnh này thì trả UNKNOWN_COMMAND
    String run(String[] parts);
}
