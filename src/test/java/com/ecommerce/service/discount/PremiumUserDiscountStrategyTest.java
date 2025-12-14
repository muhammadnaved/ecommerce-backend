package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PremiumUserDiscountStrategyTest {

    private PremiumUserDiscountStrategy strategy;
    private Order order;
    private User premiumUser;
    private User regularUser;

    @BeforeEach
    void setup() {
        strategy = new PremiumUserDiscountStrategy(0.10);
        
        order = Order.builder()
                .orderTotal(new BigDecimal("100.00"))
                .build();

        premiumUser = User.builder()
                .role(User.UserRole.PREMIUM_USER)
                .build();

        regularUser = User.builder()
                .role(User.UserRole.USER)
                .build();
    }

    @Test
    void shouldApply10PercentDiscountForPremiumUser() {
        BigDecimal discount = strategy.calculateDiscount(order, premiumUser);
        
        assertThat(discount).isEqualByComparingTo(new BigDecimal("10.00"));
    }

    @Test
    void shouldNotApplyDiscountForRegularUser() {
        BigDecimal discount = strategy.calculateDiscount(order, regularUser);
        
        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldHandleLargeOrderAmounts() {
        order.setOrderTotal(new BigDecimal("1000.00"));
        
        BigDecimal discount = strategy.calculateDiscount(order, premiumUser);
        
        assertThat(discount).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    void shouldHandleZeroOrderTotal() {
        order.setOrderTotal(BigDecimal.ZERO);
        
        BigDecimal discount = strategy.calculateDiscount(order, premiumUser);
        
        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldNotApplyDiscountForAdmin() {
        User admin = User.builder()
                .role(User.UserRole.ADMIN)
                .build();
        
        BigDecimal discount = strategy.calculateDiscount(order, admin);
        
        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }
}

