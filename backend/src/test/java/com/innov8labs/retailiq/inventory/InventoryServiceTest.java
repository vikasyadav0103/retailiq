package com.innov8labs.retailiq.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductRepository;
import com.innov8labs.retailiq.merchant.Merchant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock private InventoryBalanceRepository inventoryRepository;
    @Mock private ProductRepository productRepository;

    private InventoryService inventoryService;
    private UUID merchantId;
    private UUID productId;
    private Product product;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(inventoryRepository, productRepository);
        merchantId = UUID.randomUUID();
        productId = UUID.randomUUID();
        product = new Product(new Merchant("Demo Store", "Demo Owner", "INR"),
                "SKU-1", "Rice", new BigDecimal("50.00"));
    }

    @Test
    void createsInventoryBalanceForOwnedProduct() {
        when(productRepository.findByIdAndMerchantId(productId, merchantId)).thenReturn(Optional.of(product));
        when(inventoryRepository.findByProductIdAndProductMerchantId(productId, merchantId)).thenReturn(Optional.empty());
        when(inventoryRepository.save(any(InventoryBalance.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InventoryBalance saved = inventoryService.upsert(merchantId, productId,
                new UpdateInventoryRequest(new BigDecimal("25.000"), new BigDecimal("5.000")));

        assertThat(saved.getProduct()).isSameAs(product);
        assertThat(saved.getQuantityOnHand()).isEqualByComparingTo("25");
        assertThat(saved.getReorderLevel()).isEqualByComparingTo("5");
        verify(inventoryRepository).save(any(InventoryBalance.class));
    }

    @Test
    void updatesExistingInventoryBalance() {
        InventoryBalance existing = mock(InventoryBalance.class);
        when(existing.getId()).thenReturn(UUID.randomUUID());
        when(productRepository.findByIdAndMerchantId(productId, merchantId)).thenReturn(Optional.of(product));
        when(inventoryRepository.findByProductIdAndProductMerchantId(productId, merchantId)).thenReturn(Optional.of(existing));
        when(inventoryRepository.save(existing)).thenReturn(existing);

        inventoryService.upsert(merchantId, productId,
                new UpdateInventoryRequest(new BigDecimal("12"), new BigDecimal("3")));

        verify(existing).updateLevels(new BigDecimal("12"), new BigDecimal("3"));
        verify(inventoryRepository).save(existing);
    }

    @Test
    void rejectsNegativeQuantityBeforeDatabaseAccess() {
        assertThatThrownBy(() -> inventoryService.upsert(merchantId, productId,
                new UpdateInventoryRequest(new BigDecimal("-1"), BigDecimal.ZERO)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(productRepository, inventoryRepository);
    }

    @Test
    void rejectsNegativeReorderLevelBeforeDatabaseAccess() {
        assertThatThrownBy(() -> inventoryService.upsert(merchantId, productId,
                new UpdateInventoryRequest(BigDecimal.ZERO, new BigDecimal("-1"))))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(productRepository, inventoryRepository);
    }

    @Test
    void rejectsProductOutsideMerchantScope() {
        when(productRepository.findByIdAndMerchantId(productId, merchantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.upsert(merchantId, productId,
                new UpdateInventoryRequest(BigDecimal.ONE, BigDecimal.ZERO)))
                .isInstanceOf(InventoryService.ProductNotFoundException.class);
        verify(inventoryRepository, never()).save(any());
    }

    @Test
    void listsInventoryForRequestedMerchant() {
        when(inventoryRepository.findAllByProductMerchantId(merchantId)).thenReturn(List.of());

        assertThat(inventoryService.findAll(merchantId)).isEmpty();
        verify(inventoryRepository).findAllByProductMerchantId(merchantId);
    }
}
