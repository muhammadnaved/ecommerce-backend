package com.ecommerce.service;

import com.ecommerce.dto.request.CreateOrderRequest;
import com.ecommerce.dto.request.OrderItemRequest;
import com.ecommerce.dto.response.OrderItemResponse;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.OrderItem;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.exception.InsufficientStockException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.discount.CompositeDiscountStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductService productService;
    private final CompositeDiscountStrategy discountStrategy;
    private final CacheManager cacheManager;

    @Transactional
    public OrderResponse createOrder(Long userId, CreateOrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Order order = Order.builder()
                .user(user)
                .status(Order.OrderStatus.PENDING)
                .build();

        BigDecimal orderTotal = BigDecimal.ZERO;

        // Process each order item
        for (OrderItemRequest itemRequest : request.getItems()) {
            Product product = productService.getProductEntity(itemRequest.getProductId());

            // Validate stock availability
            if (!product.hasSufficientStock(itemRequest.getQuantity())) {
                throw new InsufficientStockException(
                        product.getName(),
                        itemRequest.getQuantity(),
                        product.getQuantity()
                );
            }

            // Calculate item total
            BigDecimal itemSubtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

            // Create order item (item-level discounts can be added here if needed)
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(product.getPrice())
                    .discountApplied(BigDecimal.ZERO)
                    .totalPrice(itemSubtotal)
                    .build();

            order.addOrderItem(orderItem);
            orderTotal = orderTotal.add(itemSubtotal);

            // Decrease product quantity
            product.setQuantity(product.getQuantity() - itemRequest.getQuantity());
        }

        // Set order total before discount calculation
        order.setOrderTotal(orderTotal);

        // Calculate discount using strategy pattern
        BigDecimal discount = discountStrategy.calculateDiscount(order, user);
        order.setDiscountApplied(discount);

        // Calculate final total
        BigDecimal finalTotal = orderTotal.subtract(discount);
        order.setFinalTotal(finalTotal);
        order.setStatus(Order.OrderStatus.CONFIRMED);

        order = orderRepository.save(order);
        log.info("Order created: Order ID {} for user {}", order.getId(), user.getUsername());

        // Evict products cache to reflect updated quantities
        var productsCache = cacheManager.getCache("products");
        if (productsCache != null) {
            productsCache.clear();
            log.debug("Products cache evicted after order creation");
        }

        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getUserOrders(Long userId, Pageable pageable) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Page<Order> orders = orderRepository.findByUser(user, pageable);
        return orders.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        Page<Order> orders = orderRepository.findAll(pageable);
        return orders.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return mapToResponse(order);
    }

    private OrderResponse mapToResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getOrderItems().stream()
                .map(this::mapItemToResponse)
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .id(order.getId())
                .userId(order.getUser().getId())
                .username(order.getUser().getUsername())
                .items(itemResponses)
                .orderTotal(order.getOrderTotal())
                .discountApplied(order.getDiscountApplied())
                .finalTotal(order.getFinalTotal())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    private OrderItemResponse mapItemToResponse(OrderItem item) {
        return OrderItemResponse.builder()
                .id(item.getId())
                .productId(item.getProduct().getId())
                .productName(item.getProduct().getName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .discountApplied(item.getDiscountApplied())
                .totalPrice(item.getTotalPrice())
                .build();
    }
}

