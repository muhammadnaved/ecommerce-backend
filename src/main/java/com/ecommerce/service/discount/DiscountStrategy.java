package com.ecommerce.service.discount;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;

import java.math.BigDecimal;

public interface DiscountStrategy {
    
    /**
     * Calculates the discount amount for an order based on user and order details.
     * 
     * @param order The order to calculate discount for
     * @param user The user placing the order
     * @return The discount amount (not percentage)
     */
    BigDecimal calculateDiscount(Order order, User user);
    
    /**
     * Returns the priority/order of this strategy (lower number = higher priority).
     * Used when combining multiple discounts.
     */
    int getPriority();
}

