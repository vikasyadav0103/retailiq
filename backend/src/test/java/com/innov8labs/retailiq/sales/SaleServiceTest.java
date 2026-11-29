package com.innov8labs.retailiq.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductRepository;
import com.innov8labs.retailiq.inventory.InventoryBalance;
import com.innov8labs.retailiq.inventory.InventoryBalanceRepository;
import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {
    @Mock private SaleRepository saleRepository;
    @Mock private SaleItemRepository saleItemRepository;
    @Mock private MerchantRepository merchantRepository;
    @Mock private ProductRepository productRepository;
    @Mock private InventoryBalanceRepository inventoryRepository;

    private SaleService service;
    private UUID merchantId;
    private UUID productId;
    private Merchant merchant;
    private Product product;
    private InventoryBalance balance;

    @BeforeEach
    void setUp() {
        service = new SaleService(saleRepository, saleItemRepository, merchantRepository, productRepository, inventoryRepository);
        merchantId = UUID.randomUUID();
        productId = UUID.randomUUID();
        merchant = new Merchant("Demo Store", "Demo Owner", "INR");
        product = new Product(merchant, "SKU-1", "Rice", new BigDecimal("50.00"));
        balance = mock(InventoryBalance.class);
    }

    @Test
    void createsSaleCalculatesTotalAndDecrementsStock() {
        when(saleRepository.existsByMerchantIdAndSaleReferenceIgnoreCase(merchantId, "SALE-1")).thenReturn(false);
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(productRepository.findByIdAndMerchantId(productId, merchantId)).thenReturn(Optional.of(product));
        when(inventoryRepository.findByProductIdAndProductMerchantId(productId, merchantId)).thenReturn(Optional.of(balance));
        when(balance.getQuantityOnHand()).thenReturn(new BigDecimal("10.000"));
        when(balance.getReorderLevel()).thenReturn(new BigDecimal("2.000"));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Sale sale = service.create(merchantId, new CreateSaleRequest(" SALE-1 ",
                Instant.parse("2026-11-28T10:00:00Z"),
                List.of(new CreateSaleRequest.SaleLineRequest(productId, new BigDecimal("3.000")))));

        assertThat(sale.getTotalAmount()).isEqualByComparingTo("150.00");
        assertThat(sale.getCurrencyCode()).isEqualTo("INR");
        verify(balance).updateLevels(new BigDecimal("7.000"), new BigDecimal("2.000"));
        verify(saleItemRepository).saveAll(any());
    }

    @Test
    void rejectsDuplicateSaleReference() {
        when(saleRepository.existsByMerchantIdAndSaleReferenceIgnoreCase(merchantId, "SALE-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(merchantId, new CreateSaleRequest("SALE-1", Instant.now(),
                List.of(new CreateSaleRequest.SaleLineRequest(productId, BigDecimal.ONE)))))
                .isInstanceOf(SaleService.DuplicateSaleReferenceException.class);
        verifyNoInteractions(merchantRepository, productRepository, inventoryRepository);
    }

    @Test
    void rejectsNonPositiveQuantityBeforeDatabaseAccess() {
        assertThatThrownBy(() -> service.create(merchantId, new CreateSaleRequest("SALE-1", Instant.now(),
                List.of(new CreateSaleRequest.SaleLineRequest(productId, BigDecimal.ZERO)))))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(saleRepository, merchantRepository, productRepository, inventoryRepository);
    }

    @Test
    void rejectsProductOwnedByAnotherMerchant() {
        when(saleRepository.existsByMerchantIdAndSaleReferenceIgnoreCase(merchantId, "SALE-1")).thenReturn(false);
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(productRepository.findByIdAndMerchantId(productId, merchantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(merchantId, new CreateSaleRequest("SALE-1", Instant.now(),
                List.of(new CreateSaleRequest.SaleLineRequest(productId, BigDecimal.ONE)))))
                .isInstanceOf(SaleService.ProductNotFoundException.class);
        verify(saleRepository, never()).save(any());
    }

    @Test
    void rejectsSaleWhenStockIsInsufficient() {
        when(saleRepository.existsByMerchantIdAndSaleReferenceIgnoreCase(merchantId, "SALE-1")).thenReturn(false);
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(productRepository.findByIdAndMerchantId(productId, merchantId)).thenReturn(Optional.of(product));
        when(inventoryRepository.findByProductIdAndProductMerchantId(productId, merchantId)).thenReturn(Optional.of(balance));
        when(balance.getQuantityOnHand()).thenReturn(new BigDecimal("1.000"));

        assertThatThrownBy(() -> service.create(merchantId, new CreateSaleRequest("SALE-1", Instant.now(),
                List.of(new CreateSaleRequest.SaleLineRequest(productId, new BigDecimal("2.000"))))))
                .isInstanceOf(SaleService.InsufficientInventoryException.class);
        verify(saleRepository, never()).save(any());
        verify(balance, never()).updateLevels(any(), any());
    }
}
