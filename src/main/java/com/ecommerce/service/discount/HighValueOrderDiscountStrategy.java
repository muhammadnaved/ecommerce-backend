package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class HighValueOrderDiscountStrategy implements DiscountStrategy {

    private final BigDecimal highValueThreshold;
    private final BigDecimal highValueDiscountRate;

    public HighValueOrderDiscountStrategy(
            @Value("${app.discount.high-value-threshold:500.00}") BigDecimal highValueThreshold,
            @Value("${app.discount.high-value-discount:0.05}") double highValueDiscountRate) {
        this.highValueThreshold = highValueThreshold;
        this.highValueDiscountRate = BigDecimal.valueOf(highValueDiscountRate);
    }

    @Override
    public BigDecimal calculateDiscount(Order order, User user) {
        if (order.getOrderTotal().compareTo(highValueThreshold) > 0) {
            return order.getOrderTotal().multiply(highValueDiscountRate);
        }
        return BigDecimal.ZERO;
    }

    @Override
    public int getPriority() {
        return 2; // Applied after role-based discount
    }
}

