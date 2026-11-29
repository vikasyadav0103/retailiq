package com.innov8labs.retailiq.dashboard;
import java.math.BigDecimal; import java.util.UUID;
import com.innov8labs.retailiq.expenses.ExpenseRepository; import com.innov8labs.retailiq.inventory.InventoryBalanceRepository; import com.innov8labs.retailiq.merchant.*; import com.innov8labs.retailiq.receivables.ReceivableRepository; import com.innov8labs.retailiq.sales.SaleRepository;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
@Service @Transactional(readOnly=true)
public class DashboardSummaryService {
 private final MerchantRepository merchants; private final SaleRepository sales; private final ExpenseRepository expenses; private final ReceivableRepository receivables; private final InventoryBalanceRepository inventory;
 public DashboardSummaryService(MerchantRepository m,SaleRepository s,ExpenseRepository e,ReceivableRepository r,InventoryBalanceRepository i){merchants=m;sales=s;expenses=e;receivables=r;inventory=i;}
 public DashboardSummary getSummary(UUID id){Merchant merchant=merchants.findById(id).orElseThrow(()->new MerchantNotFoundException("Merchant not found: "+id)); BigDecimal s=zero(sales.sumTotalAmountByMerchantId(id)),e=zero(expenses.sumAmountByMerchantId(id)); return new DashboardSummary(id,merchant.getCurrencyCode(),s,e,s.subtract(e),zero(receivables.sumOutstandingByMerchantId(id)),sales.countByMerchantId(id),expenses.countByMerchantId(id),receivables.countOpenByMerchantId(id),inventory.countByProductMerchantId(id),inventory.countLowStockByProductMerchantId(id));}
 private BigDecimal zero(BigDecimal n){return n==null?BigDecimal.ZERO:n;}
 public static class MerchantNotFoundException extends RuntimeException {public MerchantNotFoundException(String m){super(m);}}
}