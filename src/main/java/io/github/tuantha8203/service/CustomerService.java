package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Customer;
import io.github.tuantha8203.repository.CustomerRepository;

public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public long getPoints(String name) {
        Customer customer = customerRepository.findByName(name);
        if (customer == null) {
            return 0;
        }
        return customer.getPoints();
    }
}
