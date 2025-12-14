package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class PremiumUserDiscountStrategy implements DiscountStrategy {

    private final BigDecimal premiumDiscountRate;

    public PremiumUserDiscountStrategy(
            @Value("${app.discount.premium-user-discount:0.10}") double premiumDiscountRate) {
        this.premiumDiscountRate = BigDecimal.valueOf(premiumDiscountRate);
    }

    @Override
    public BigDecimal calculateDiscount(Order order, User user) {
        if (user.getRole() == User.UserRole.PREMIUM_USER) {
            return order.getOrderTotal().multiply(premiumDiscountRate);
        }
        return BigDecimal.ZERO;
    }

    @Override
    public int getPriority() {
        return 1; // High priority - applied first
    }
}

