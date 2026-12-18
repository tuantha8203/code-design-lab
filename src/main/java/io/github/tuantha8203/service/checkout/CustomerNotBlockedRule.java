package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.CustomerRepository;

public class CustomerNotBlockedRule implements CheckoutRule<CheckoutRequest> {

    private final CustomerRepository customerRepository;

    public CustomerNotBlockedRule(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public void check(CheckoutRequest request) {
        if (customerRepository.isBlocked(request.customer())) {
            throw new ShopException(ErrorCode.CUSTOMER_BLOCKED);
        }
    }
}
