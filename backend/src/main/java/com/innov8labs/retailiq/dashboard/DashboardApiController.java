package com.innov8labs.retailiq.dashboard;
import java.util.UUID; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/merchants/{merchantId}/dashboard") @CrossOrigin(origins="${retailiq.frontend-origin:http://localhost:5173}")
public class DashboardApiController {private final DashboardSummaryService dashboard; public DashboardApiController(DashboardSummaryService d){dashboard=d;} @GetMapping("/summary") public DashboardSummary getSummary(@PathVariable UUID merchantId){return dashboard.getSummary(merchantId);}}