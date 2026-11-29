package com.innov8labs.retailiq.receivables;

import java.util.List;
import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class ReceivableService {
    private final ReceivableRepository receivableRepository;
    private final MerchantRepository merchantRepository;

    public ReceivableService(ReceivableRepository receivableRepository, MerchantRepository merchantRepository) {
        this.receivableRepository = receivableRepository;
        this.merchantRepository = merchantRepository;
    }

    public List<Receivable> findAll(UUID merchantId) {
        requireMerchantId(merchantId);
        return receivableRepository.findAllByMerchantIdOrderByDueDateAsc(merchantId);
    }

    @Transactional
    public Receivable create(UUID merchantId, CreateReceivableRequest request) {
        requireMerchantId(merchantId);
        if (request == null) throw new IllegalArgumentException("Receivable details are required");

        String invoiceNumber = normalize(request.invoiceNumber(), "Invoice number");
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new IllegalArgumentException("Invoice amount must be greater than zero");
        }
        if (request.dueDate() == null) throw new IllegalArgumentException("Due date is required");
        if (request.customerName() != null && request.customerName().length() > 160) {
            throw new IllegalArgumentException("Customer name must be at most 160 characters");
        }

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new MerchantNotFoundException(merchantId));
        if (receivableRepository.existsByMerchantIdAndInvoiceNumber(merchantId, invoiceNumber)) {
            throw new DuplicateInvoiceException(invoiceNumber);
        }

        Receivable receivable = new Receivable(merchant, invoiceNumber, request.amount(), request.amount(),
                merchant.getCurrencyCode(), request.dueDate());
        return receivableRepository.save(receivable);
    }

    private static void requireMerchantId(UUID merchantId) {
        if (merchantId == null) throw new IllegalArgumentException("Merchant id is required");
    }

    private static String normalize(String value, String field) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }

    public static class MerchantNotFoundException extends RuntimeException {
        public MerchantNotFoundException(UUID merchantId) { super("Merchant not found: " + merchantId); }
    }

    public static class DuplicateInvoiceException extends RuntimeException {
        public DuplicateInvoiceException(String invoiceNumber) {
            super("Invoice already exists for merchant: " + invoiceNumber);
        }
    }
}
