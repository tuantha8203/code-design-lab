package io.github.tuantha8203.repository;

public interface CustomerRepository {

    void setBlocked(String customer, boolean blocked);

    // Khách chưa từng xuất hiện thì coi như không bị khoá
    boolean isBlocked(String customer);

    // Cộng dồn, số âm là trừ đi
    void addPoints(String customer, long points);

    // Khách chưa từng xuất hiện thì có 0 điểm
    long findPoints(String customer);
}
