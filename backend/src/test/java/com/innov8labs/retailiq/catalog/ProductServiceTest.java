package com.innov8labs.retailiq.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock private ProductRepository productRepository;
    @Mock private MerchantRepository merchantRepository;

    private ProductService productService;
    private UUID merchantId;
    private Merchant merchant;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, merchantRepository);
        merchantId = UUID.randomUUID();
        merchant = new Merchant("Demo Store", "Demo Owner", "INR");
    }

    @Test
    void createsProductForMerchantAndNormalizesText() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(productRepository.existsByMerchantIdAndSkuIgnoreCase(merchantId, "RICE-01")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product created = productService.create(merchantId,
                new CreateProductRequest(" RICE-01 ", " Basmati Rice ", null, new BigDecimal("120.00")));

        assertThat(created.getSku()).isEqualTo("RICE-01");
        assertThat(created.getName()).isEqualTo("Basmati Rice");
        assertThat(created.getUnitPrice()).isEqualByComparingTo("120.00");
        assertThat(created.getMerchant()).isSameAs(merchant);
    }

    @Test
    void rejectsDuplicateSkuWithoutSaving() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(productRepository.existsByMerchantIdAndSkuIgnoreCase(merchantId, "RICE-01")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(merchantId,
                new CreateProductRequest("RICE-01", "Rice", null, new BigDecimal("10.00"))))
                .isInstanceOf(ProductService.DuplicateProductSkuException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void rejectsMissingMerchant() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(merchantId,
                new CreateProductRequest("SKU-1", "Tea", null, new BigDecimal("20.00"))))
                .isInstanceOf(ProductService.MerchantNotFoundException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void rejectsNegativePriceBeforeDatabaseWrite() {
        assertThatThrownBy(() -> productService.create(merchantId,
                new CreateProductRequest("SKU-1", "Tea", null, new BigDecimal("-1.00"))))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(merchantRepository, productRepository);
    }

    @Test
    void productLookupCannotEscapeMerchantScope() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findByIdAndMerchantId(productId, merchantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(merchantId, productId))
                .isInstanceOf(ProductService.ProductNotFoundException.class);
    }
}
