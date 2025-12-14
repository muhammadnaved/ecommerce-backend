package com.ecommerce.service;

import com.ecommerce.dto.request.CreateOrderRequest;
import com.ecommerce.dto.request.OrderItemRequest;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.exception.InsufficientStockException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.discount.CompositeDiscountStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductService productService;

    @Mock
    private CompositeDiscountStrategy discountStrategy;

    @Mock
    private CacheManager cacheManager;

    @Mock
    private Cache cache;

    @InjectMocks
    private OrderService orderService;

    private User testUser;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .role(User.UserRole.USER)
                .build();

        testProduct = Product.builder()
                .id(1L)
                .name("Test Product")
                .price(new BigDecimal("100.00"))
                .quantity(10)
                .build();

        // Mock cache manager (lenient since not all tests use it)
        lenient().when(cacheManager.getCache("products")).thenReturn(cache);
    }

    @Test
    void shouldCreateOrderSuccessfully() {
        // given
        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(2);
        request.setItems(List.of(itemRequest));

        when(userRepository.findById(1L)).thenReturn(java.util.Optional.of(testUser));
        when(productService.getProductEntity(1L)).thenReturn(testProduct);
        when(discountStrategy.calculateDiscount(any(), any())).thenReturn(BigDecimal.ZERO);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(1L);
            return o;
        });

        // when
        var response = orderService.createOrder(1L, request);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getOrderTotal()).isEqualByComparingTo(new BigDecimal("200.00"));
        verify(productService).getProductEntity(1L);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void shouldThrowExceptionWhenInsufficientStock() {
        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(100); // more than available
        request.setItems(List.of(itemRequest));

        when(userRepository.findById(1L)).thenReturn(java.util.Optional.of(testUser));
        when(productService.getProductEntity(1L)).thenReturn(testProduct);

        assertThatThrownBy(() -> orderService.createOrder(1L, request))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock");

        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldDecreaseProductQuantityAfterOrder() {
        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(3);
        request.setItems(List.of(itemRequest));

        when(userRepository.findById(1L)).thenReturn(java.util.Optional.of(testUser));
        when(productService.getProductEntity(1L)).thenReturn(testProduct);
        when(discountStrategy.calculateDiscount(any(), any())).thenReturn(BigDecimal.ZERO);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(1L);
            return o;
        });

        orderService.createOrder(1L, request);

        assertThat(testProduct.getQuantity()).isEqualTo(7); // 10 - 3
    }

    @Test
    void shouldApplyDiscountToOrder() {
        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(1);
        request.setItems(List.of(itemRequest));

        when(userRepository.findById(1L)).thenReturn(java.util.Optional.of(testUser));
        when(productService.getProductEntity(1L)).thenReturn(testProduct);
        when(discountStrategy.calculateDiscount(any(), any())).thenReturn(new BigDecimal("10.00"));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(1L);
            return o;
        });

        var response = orderService.createOrder(1L, request);

        assertThat(response.getDiscountApplied()).isEqualByComparingTo(new BigDecimal("10.00"));
        assertThat(response.getFinalTotal()).isEqualByComparingTo(new BigDecimal("90.00"));
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {
        CreateOrderRequest request = new CreateOrderRequest();

        when(userRepository.findById(999L)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> orderService.createOrder(999L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldHandleMultipleOrderItems() {
        CreateOrderRequest request = new CreateOrderRequest();
        
        OrderItemRequest item1 = new OrderItemRequest();
        item1.setProductId(1L);
        item1.setQuantity(2);
        
        OrderItemRequest item2 = new OrderItemRequest();
        item2.setProductId(2L);
        item2.setQuantity(1);
        
        Product product2 = Product.builder()
                .id(2L)
                .name("Product 2")
                .price(new BigDecimal("50.00"))
                .quantity(5)
                .build();
        
        request.setItems(List.of(item1, item2));

        when(userRepository.findById(1L)).thenReturn(java.util.Optional.of(testUser));
        when(productService.getProductEntity(1L)).thenReturn(testProduct);
        when(productService.getProductEntity(2L)).thenReturn(product2);
        when(discountStrategy.calculateDiscount(any(), any())).thenReturn(BigDecimal.ZERO);
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.setId(1L);
            return o;
        });

        var response = orderService.createOrder(1L, request);

        // 100 * 2 + 50 * 1 = 250
        assertThat(response.getOrderTotal()).isEqualByComparingTo(new BigDecimal("250.00"));
        assertThat(testProduct.getQuantity()).isEqualTo(8);
        assertThat(product2.getQuantity()).isEqualTo(4);
    }
}

