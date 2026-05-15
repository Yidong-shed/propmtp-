package com.promptforge.controller;

import com.promptforge.dto.response.ApiResponse;
import com.promptforge.dto.response.DashboardResponse;
import com.promptforge.security.UserPrincipal;
import com.promptforge.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard(
            @AuthenticationPrincipal UserPrincipal principal) {
        DashboardResponse data = dashboardService.getDashboard(principal.getId());
        return ResponseEntity.ok(ApiResponse.ok(data));
    }
}
