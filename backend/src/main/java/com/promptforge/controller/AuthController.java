package com.promptforge.controller;

import com.promptforge.dto.request.LoginRequest;
import com.promptforge.dto.request.RegisterRequest;
import com.promptforge.dto.response.ApiResponse;
import com.promptforge.dto.response.AuthResponse;
import com.promptforge.security.UserPrincipal;
import com.promptforge.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse result = userService.register(request);
        return ResponseEntity.ok(ApiResponse.ok("Registration successful", result));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse result = userService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Login successful", result));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@RequestBody RefreshBody body) {
        AuthResponse result = userService.refresh(body.refreshToken);
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed", result));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestBody RefreshBody body) {
        userService.logout(body.refreshToken);
        return ResponseEntity.ok(ApiResponse.ok("Logged out", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthResponse.UserInfo>> me(@AuthenticationPrincipal UserPrincipal principal) {
        var user = userService.getMe(principal.getId());
        var info = AuthResponse.UserInfo.builder()
                .id(user.getId().toString())
                .username(user.getUsername())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .build();
        return ResponseEntity.ok(ApiResponse.ok(info));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<AuthResponse.UserInfo>>> listUsers() {
        var users = userService.listAll().stream()
                .map(u -> AuthResponse.UserInfo.builder()
                        .id(u.getId().toString())
                        .username(u.getUsername())
                        .email(u.getEmail())
                        .build())
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(users));
    }

    record RefreshBody(String refreshToken) {}
}
