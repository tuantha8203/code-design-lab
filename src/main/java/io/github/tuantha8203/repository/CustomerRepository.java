package io.github.tuantha8203.repository;

public interface CustomerRepository {

    void setBlocked(String customer, boolean blocked);

    // Khách chưa từng xuất hiện thì coi như không bị khoá
    boolean isBlocked(String customer);
}
