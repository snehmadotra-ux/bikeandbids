package com.bikeandbids.common.controller;

import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.common.util.TimeProvider;
import java.time.Instant;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final TimeProvider timeProvider;

    public HealthController(TimeProvider timeProvider) {
        this.timeProvider = timeProvider;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> health() {
        Instant now = timeProvider.now();
        return ApiResponse.ok(Map.of(
                "service", "bike-and-bids-backend",
                "status", "UP",
                "serverTimeUtc", now
        ));
    }
}
