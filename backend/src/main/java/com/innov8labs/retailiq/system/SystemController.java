package com.innov8labs.retailiq.system;

import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public class SystemController {

    @GetMapping("/health")
    public SystemHealthResponse health() {
        return new SystemHealthResponse("UP", "RetailIQ API is running", Instant.now());
    }

    public record SystemHealthResponse(String status, String message, Instant timestamp) {
    }
}
