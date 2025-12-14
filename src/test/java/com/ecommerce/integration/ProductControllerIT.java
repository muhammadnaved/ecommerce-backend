package com.ecommerce.integration;

import com.ecommerce.dto.request.CreateProductRequest;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        userRepository.deleteAll();

        // create admin user
        User admin = User.builder()
                .username("admin")
                .email("admin@test.com")
                .password(passwordEncoder.encode("password"))
                .role(User.UserRole.ADMIN)
                .build();
        admin = userRepository.save(admin);
        adminToken = generateToken(admin);

        // create regular user
        User regularUser = User.builder()
                .username("user")
                .email("user@test.com")
                .password(passwordEncoder.encode("password"))
                .role(User.UserRole.USER)
                .build();
        regularUser = userRepository.save(regularUser);
        userToken = generateToken(regularUser);
    }

    private String generateToken(User user) {
        UserPrincipal userPrincipal = UserPrincipal.create(user);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userPrincipal, null, userPrincipal.getAuthorities());
        return jwtTokenProvider.generateToken(auth);
    }

    @Test
    void shouldGetAllProductsWithoutAuth() throws Exception {
        Product product = Product.builder()
                .name("Test Product")
                .price(new BigDecimal("99.99"))
                .quantity(10)
                .build();
        productRepository.save(product);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized()); // requires auth
    }

    @Test
    void shouldGetAllProductsWithAuth() throws Exception {
        Product product = Product.builder()
                .name("Test Product")
                .price(new BigDecimal("99.99"))
                .quantity(10)
                .build();
        productRepository.save(product);

        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].name").value("Test Product"));
    }

    @Test
    void shouldCreateProductAsAdmin() throws Exception {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("New Product");
        request.setDescription("Description here");
        request.setPrice(new BigDecimal("199.99"));
        request.setQuantity(5);

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("New Product"))
                .andExpect(jsonPath("$.price").value(199.99));
    }

    @Test
    void shouldForbidProductCreationForNonAdmin() throws Exception {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("New Product");
        request.setPrice(new BigDecimal("199.99"));
        request.setQuantity(5);

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldGetProductById() throws Exception {
        Product product = Product.builder()
                .name("Specific Product")
                .price(new BigDecimal("49.99"))
                .quantity(20)
                .build();
        product = productRepository.save(product);

        mockMvc.perform(get("/api/products/" + product.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(product.getId()))
                .andExpect(jsonPath("$.name").value("Specific Product"));
    }

    @Test
    void shouldUpdateProductAsAdmin() throws Exception {
        Product product = Product.builder()
                .name("Original Name")
                .price(new BigDecimal("100.00"))
                .quantity(10)
                .build();
        product = productRepository.save(product);

        CreateProductRequest updateRequest = new CreateProductRequest();
        updateRequest.setName("Updated Name");
        updateRequest.setPrice(new BigDecimal("150.00"));
        updateRequest.setQuantity(15);

        mockMvc.perform(put("/api/products/" + product.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"));
    }

    @Test
    void shouldDeleteProductAsAdmin() throws Exception {
        Product product = Product.builder()
                .name("To Delete")
                .price(new BigDecimal("50.00"))
                .quantity(5)
                .build();
        product = productRepository.save(product);

        mockMvc.perform(delete("/api/products/" + product.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // verify soft deleted
        Product deleted = productRepository.findById(product.getId()).orElseThrow();
        assert deleted.getDeleted();
    }

    @Test
    void shouldSearchProducts() throws Exception {
        Product product1 = Product.builder()
                .name("Laptop")
                .price(new BigDecimal("999.99"))
                .quantity(10)
                .build();
        Product product2 = Product.builder()
                .name("Mouse")
                .price(new BigDecimal("29.99"))
                .quantity(50)
                .build();
        productRepository.save(product1);
        productRepository.save(product2);

        mockMvc.perform(get("/api/products/search")
                        .param("name", "Laptop")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].name").value("Laptop"));
    }
}

