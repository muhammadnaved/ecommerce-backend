package com.ecommerce.service;

import com.ecommerce.dto.request.CreateProductRequest;
import com.ecommerce.dto.request.UpdateProductRequest;
import com.ecommerce.dto.response.ProductResponse;
import com.ecommerce.entity.Product;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .name("Test Laptop")
                .description("A test laptop")
                .price(new BigDecimal("999.99"))
                .quantity(10)
                .deleted(false)
                .build();
    }

    @Test
    void shouldGetAllProducts() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(List.of(sampleProduct), pageable, 1);
        when(productRepository.findAllActive(any(Pageable.class))).thenReturn(productPage);

        // when
        Page<ProductResponse> result = productService.getAllProducts(pageable);

        // then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Test Laptop");
        verify(productRepository).findAllActive(pageable);
    }

    @Test
    void shouldGetProductById() {
        when(productRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleProduct));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Test Laptop");
        assertThat(response.getPrice()).isEqualByComparingTo(new BigDecimal("999.99"));
    }

    @Test
    void getProductById_shouldThrowExceptionWhenNotFound() {
        when(productRepository.findByIdAndDeletedFalse(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    void createProduct_shouldSaveNewProduct() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("New Product");
        request.setDescription("Description");
        request.setPrice(new BigDecimal("199.99"));
        request.setQuantity(5);

        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            p.setId(2L);
            return p;
        });

        ProductResponse response = productService.createProduct(request);

        assertThat(response.getName()).isEqualTo("New Product");
        assertThat(response.getPrice()).isEqualByComparingTo(new BigDecimal("199.99"));
        assertThat(response.getQuantity()).isEqualTo(5);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        Product saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("New Product");
        assertThat(saved.getDeleted()).isFalse();
    }

    @Test
    void updateProduct_shouldUpdateExistingProduct() {
        when(productRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        UpdateProductRequest updateRequest = new UpdateProductRequest();
        updateRequest.setName("Updated Name");
        updateRequest.setPrice(new BigDecimal("899.99"));

        ProductResponse response = productService.updateProduct(1L, updateRequest);

        verify(productRepository).save(any(Product.class));
        assertThat(response).isNotNull();
    }

    @Test
    void updateProduct_shouldOnlyUpdateProvidedFields() {
        when(productRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateProductRequest updateRequest = new UpdateProductRequest();
        updateRequest.setQuantity(20);

        productService.updateProduct(1L, updateRequest);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        Product updated = captor.getValue();
        assertThat(updated.getQuantity()).isEqualTo(20);
        assertThat(updated.getName()).isEqualTo("Test Laptop"); // unchanged
    }

    @Test
    void deleteProduct_shouldSoftDelete() {
        when(productRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        productService.deleteProduct(1L);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getDeleted()).isTrue();
    }

    @Test
    void searchProducts_shouldFilterByCriteria() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(List.of(sampleProduct), pageable, 1);
        when(productRepository.searchProducts(eq("laptop"), any(), any(), eq(true), any()))
                .thenReturn(productPage);

        Page<ProductResponse> result = productService.searchProducts("laptop", null, null, true, pageable);

        assertThat(result.getContent()).hasSize(1);
        verify(productRepository).searchProducts("laptop", null, null, true, pageable);
    }
}

