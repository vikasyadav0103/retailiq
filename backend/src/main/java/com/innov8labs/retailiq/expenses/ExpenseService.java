package com.innov8labs.retailiq.expenses;

import java.util.List;
import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class ExpenseService {
    private final ExpenseRepository expenseRepository;
    private final MerchantRepository merchantRepository;

    public ExpenseService(ExpenseRepository expenseRepository, MerchantRepository merchantRepository) {
        this.expenseRepository = expenseRepository;
        this.merchantRepository = merchantRepository;
    }

    public List<Expense> findAll(UUID merchantId) {
        requireMerchantId(merchantId);
        return expenseRepository.findAllByMerchantIdOrderByIncurredAtDesc(merchantId);
    }

    @Transactional
    public Expense create(UUID merchantId, CreateExpenseRequest request) {
        requireMerchantId(merchantId);
        if (request == null) {
            throw new IllegalArgumentException("Expense details are required");
        }
        String category = normalize(request.category(), "Expense category");
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new IllegalArgumentException("Expense amount must be greater than zero");
        }
        if (request.incurredAt() == null) {
            throw new IllegalArgumentException("Expense date is required");
        }
        if (request.description() != null && request.description().length() > 500) {
            throw new IllegalArgumentException("Description must be at most 500 characters");
        }

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new MerchantNotFoundException(merchantId));
        Expense expense = new Expense(merchant, category, request.amount(),
                merchant.getCurrencyCode(), request.incurredAt());
        return expenseRepository.save(expense);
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
}
