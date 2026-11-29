package com.innov8labs.retailiq.dashboard;

import java.util.UUID;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/merchants/{merchantId}/inventory")
@CrossOrigin(origins="${retailiq.frontend-origin:http://localhost:5173}")
public class ProductDemandApiController {
    private final ProductDemandService demand;

    public ProductDemandApiController(ProductDemandService demand) {
        this.demand = demand;
    }

    @GetMapping("/demand-analysis")
    public ProductDemandAnalysis getDemandAnalysis(@PathVariable UUID merchantId) {
        return demand.analyze(merchantId);
    }
}
