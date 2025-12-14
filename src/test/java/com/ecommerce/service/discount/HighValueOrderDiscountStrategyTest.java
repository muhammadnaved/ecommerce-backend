package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class HighValueOrderDiscountStrategyTest {

    private HighValueOrderDiscountStrategy strategy;
    private Order order;
    private User user;

    @BeforeEach
    void init() {
        strategy = new HighValueOrderDiscountStrategy(
                new BigDecimal("500.00"),
                0.05
        );
        
        user = User.builder()
                .role(User.UserRole.USER)
                .build();
        
        order = Order.builder().build();
    }

    @Test
    void shouldApply5PercentDiscountForOrdersOver500() {
        order.setOrderTotal(new BigDecimal("600.00"));
        
        BigDecimal discount = strategy.calculateDiscount(order, user);
        
        assertThat(discount).isEqualByComparingTo(new BigDecimal("30.00"));
    }

    @Test
    void shouldNotApplyDiscountForOrdersUnder500() {
        order.setOrderTotal(new BigDecimal("499.99"));
        
        BigDecimal discount = strategy.calculateDiscount(order, user);
        
        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldNotApplyDiscountForExact500() {
        order.setOrderTotal(new BigDecimal("500.00"));
        
        BigDecimal discount = strategy.calculateDiscount(order, user);
        
        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void worksForPremiumUsersToo() {
        User premiumUser = User.builder()
                .role(User.UserRole.PREMIUM_USER)
                .build();
        
        order.setOrderTotal(new BigDecimal("1000.00"));
        
        BigDecimal discount = strategy.calculateDiscount(order, premiumUser);
        
        assertThat(discount).isEqualByComparingTo(new BigDecimal("50.00"));
    }

    @Test
    void handlesVeryLargeOrders() {
        order.setOrderTotal(new BigDecimal("10000.00"));
        
        BigDecimal discount = strategy.calculateDiscount(order, user);
        
        assertThat(discount).isEqualByComparingTo(new BigDecimal("500.00"));
    }
}

