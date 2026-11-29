package com.innov8labs.retailiq.inventory;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record UpdateInventoryRequest(@NotNull @DecimalMin("0.000") BigDecimal quantityOnHand,
        @NotNull @DecimalMin("0.000") BigDecimal reorderLevel) {}
