package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class NoDiscountStrategy implements DiscountStrategy {

    @Override
    public BigDecimal calculateDiscount(Order order, User user) {
        // No discount for regular users
        return BigDecimal.ZERO;
    }

    @Override
    public int getPriority() {
        return 100; // Lowest priority
    }
}

