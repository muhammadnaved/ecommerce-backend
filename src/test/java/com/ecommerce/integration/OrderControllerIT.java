package com.ecommerce.integration;

import com.ecommerce.dto.request.CreateOrderRequest;
import com.ecommerce.dto.request.OrderItemRequest;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.security.JwtTokenProvider;
import com.ecommerce.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private User testUser;
    private User premiumUser;
    private Product testProduct;
    private String userToken;
    private String premiumToken;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();

        testUser = User.builder()
                .username("testuser")
                .email("test@test.com")
                .password(passwordEncoder.encode("password"))
                .role(User.UserRole.USER)
                .build();
        testUser = userRepository.save(testUser);
        userToken = generateToken(testUser);

        premiumUser = User.builder()
                .username("premium")
                .email("premium@test.com")
                .password(passwordEncoder.encode("password"))
                .role(User.UserRole.PREMIUM_USER)
                .build();
        premiumUser = userRepository.save(premiumUser);
        premiumToken = generateToken(premiumUser);

        testProduct = Product.builder()
                .name("Test Product")
                .price(new BigDecimal("100.00"))
                .quantity(50)
                .build();
        testProduct = productRepository.save(testProduct);
    }

    private String generateToken(User user) {
        UserPrincipal userPrincipal = UserPrincipal.create(user);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userPrincipal, null, userPrincipal.getAuthorities());
        return jwtTokenProvider.generateToken(auth);
    }

    @Test
    void shouldCreateOrder() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(2);
        request.setItems(List.of(item));

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderTotal").value(200.00))
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items[0].quantity").value(2));

        // verify stock decreased
        Product updated = productRepository.findById(testProduct.getId()).orElseThrow();
        assertThat(updated.getQuantity()).isEqualTo(48); // 50 - 2
    }

    @Test
    void shouldRejectOrderWithInsufficientStock() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(1000); // more than available
        request.setItems(List.of(item));

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldApplyDiscountForPremiumUser() throws Exception {
        // Create product with price that will trigger premium discount
        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(5); // 5 * 100 = 500
        request.setItems(List.of(item));

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + premiumToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderTotal").value(500.00))
                .andExpect(jsonPath("$.discountApplied").exists()); // should have discount
    }

    @Test
    void shouldGetMyOrders() throws Exception {
        // create an order first
        Order order = Order.builder()
                .user(testUser)
                .orderTotal(new BigDecimal("100.00"))
                .finalTotal(new BigDecimal("100.00"))
                .status(Order.OrderStatus.CONFIRMED)
                .build();
        orderRepository.save(order);

        mockMvc.perform(get("/api/orders/my-orders")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].orderTotal").value(100.00));
    }

    @Test
    void shouldGetOrderById() throws Exception {
        Order order = Order.builder()
                .user(testUser)
                .orderTotal(new BigDecimal("150.00"))
                .finalTotal(new BigDecimal("150.00"))
                .status(Order.OrderStatus.CONFIRMED)
                .build();
        order = orderRepository.save(order);

        mockMvc.perform(get("/api/orders/" + order.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(order.getId()))
                .andExpect(jsonPath("$.orderTotal").value(150.00));
    }

    @Test
    void shouldHandleOrderWithMultipleItems() throws Exception {
        Product product2 = Product.builder()
                .name("Product 2")
                .price(new BigDecimal("50.00"))
                .quantity(30)
                .build();
        product2 = productRepository.save(product2);

        CreateOrderRequest request = new CreateOrderRequest();
        OrderItemRequest item1 = new OrderItemRequest();
        item1.setProductId(testProduct.getId());
        item1.setQuantity(2);
        
        OrderItemRequest item2 = new OrderItemRequest();
        item2.setProductId(product2.getId());
        item2.setQuantity(3);
        
        request.setItems(List.of(item1, item2));

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderTotal").value(350.00)) // 2*100 + 3*50
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest();
        
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }
}

