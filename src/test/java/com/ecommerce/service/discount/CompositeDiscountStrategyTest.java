package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CompositeDiscountStrategyTest {

    private CompositeDiscountStrategy compositeStrategy;
    private PremiumUserDiscountStrategy premiumStrategy;
    private HighValueOrderDiscountStrategy highValueStrategy;
    private NoDiscountStrategy noDiscountStrategy;

    @BeforeEach
    void setUp() {
        premiumStrategy = new PremiumUserDiscountStrategy(0.10);
        highValueStrategy = new HighValueOrderDiscountStrategy(
                new BigDecimal("500.00"),
                0.05
        );
        noDiscountStrategy = new NoDiscountStrategy();
        
        compositeStrategy = new CompositeDiscountStrategy(
                List.of(premiumStrategy, highValueStrategy, noDiscountStrategy)
        );
    }

    @Test
    void shouldCombineMultipleDiscounts() {
        Order order = Order.builder()
                .orderTotal(new BigDecimal("600.00"))
                .build();
        User premiumUser = User.builder()
                .role(User.UserRole.PREMIUM_USER)
                .build();

        BigDecimal totalDiscount = compositeStrategy.calculateDiscount(order, premiumUser);

        // 10% premium discount = 60, 5% high value = 30, total = 90
        assertThat(totalDiscount).isEqualByComparingTo(new BigDecimal("90.00"));
    }

    @Test
    void shouldApplyOnlyApplicableDiscounts() {
        Order order = Order.builder()
                .orderTotal(new BigDecimal("300.00"))
                .build();
        User regularUser = User.builder()
                .role(User.UserRole.USER)
                .build();

        BigDecimal discount = compositeStrategy.calculateDiscount(order, regularUser);

        // No premium discount, no high value discount (under 500)
        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldApplyHighValueDiscountOnlyForNonPremiumUsers() {
        Order order = Order.builder()
                .orderTotal(new BigDecimal("600.00"))
                .build();
        User regularUser = User.builder()
                .role(User.UserRole.USER)
                .build();

        BigDecimal discount = compositeStrategy.calculateDiscount(order, regularUser);

        // Only high value discount (5% of 600 = 30)
        assertThat(discount).isEqualByComparingTo(new BigDecimal("30.00"));
    }

    @Test
    void handlesZeroDiscount() {
        Order order = Order.builder()
                .orderTotal(new BigDecimal("100.00"))
                .build();
        User regularUser = User.builder()
                .role(User.UserRole.USER)
                .build();

        BigDecimal discount = compositeStrategy.calculateDiscount(order, regularUser);

        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void excludesCompositeStrategyFromSelf() {
        // This test ensures we don't get infinite recursion
        List<DiscountStrategy> strategies = List.of(
                premiumStrategy,
                highValueStrategy,
                noDiscountStrategy,
                compositeStrategy // including self
        );
        
        CompositeDiscountStrategy strategyWithSelf = new CompositeDiscountStrategy(strategies);
        
        Order order = Order.builder()
                .orderTotal(new BigDecimal("600.00"))
                .build();
        User premiumUser = User.builder()
                .role(User.UserRole.PREMIUM_USER)
                .build();

        // Should still work without infinite recursion
        BigDecimal discount = strategyWithSelf.calculateDiscount(order, premiumUser);
        
        assertThat(discount).isEqualByComparingTo(new BigDecimal("90.00"));
    }
}

