package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CompositeDiscountStrategy implements DiscountStrategy {

    private final List<DiscountStrategy> discountStrategies;

    @Override
    public BigDecimal calculateDiscount(Order order, User user) {
        BigDecimal totalDiscount = BigDecimal.ZERO;

        // Apply all applicable discounts to the original order total
        // Discounts are additive (both can apply if conditions are met)
        // Exclude CompositeDiscountStrategy itself from the list
        for (DiscountStrategy strategy : discountStrategies) {
            if (strategy instanceof CompositeDiscountStrategy) {
                continue; // Skip self to avoid infinite recursion
            }
            
            BigDecimal strategyDiscount = strategy.calculateDiscount(order, user);
            totalDiscount = totalDiscount.add(strategyDiscount);

            if (strategyDiscount.compareTo(BigDecimal.ZERO) > 0) {
                log.debug("Applied {} discount: {}", strategy.getClass().getSimpleName(), strategyDiscount);
            }
        }

        log.debug("Total discount applied: {} on order total: {}", totalDiscount, order.getOrderTotal());
        return totalDiscount;
    }

    @Override
    public int getPriority() {
        return 0; // Composite strategy coordinates all others
    }
}

