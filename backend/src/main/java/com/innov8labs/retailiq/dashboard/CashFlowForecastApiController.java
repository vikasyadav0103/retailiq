package com.innov8labs.retailiq.dashboard;

import java.util.UUID;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/merchants/{merchantId}/dashboard")
@CrossOrigin(origins="${retailiq.frontend-origin:http://localhost:5173}")
public class CashFlowForecastApiController {
    private final CashFlowForecastService forecast;

    public CashFlowForecastApiController(CashFlowForecastService forecast) {
        this.forecast = forecast;
    }

    @GetMapping("/cash-flow-forecast")
    public CashFlowForecast getForecast(@PathVariable UUID merchantId) {
        return forecast.forecast(merchantId);
    }
}
