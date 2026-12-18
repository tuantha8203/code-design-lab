package io.github.tuantha8203.service;

import io.github.tuantha8203.repository.CustomerRepository;

public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public void block(String customer) {
        customerRepository.setBlocked(customer, true);
    }

    public void unblock(String customer) {
        customerRepository.setBlocked(customer, false);
    }

    public long getPoints(String customer) {
        return customerRepository.findPoints(customer);
    }
}
