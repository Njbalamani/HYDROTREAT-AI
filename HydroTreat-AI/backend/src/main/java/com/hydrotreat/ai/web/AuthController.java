package com.hydrotreat.ai.web;

import com.hydrotreat.ai.domain.AppUser;
import com.hydrotreat.ai.repository.AppUserRepository;
import com.hydrotreat.ai.security.JwtService;
import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.web.dto.LoginRequest;
import com.hydrotreat.ai.web.dto.LoginResponse;
import com.hydrotreat.ai.web.dto.UserInfo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository users;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthController(AuthenticationManager authenticationManager, AppUserRepository users,
                          JwtService jwtService, AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException ex) {
            auditService.record(request.username(), "USER", "LOGIN_FAILED", "AppUser", request.username(),
                    Map.of("reason", "bad_credentials"), http.getRemoteAddr());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        AppUser user = users.findByUsername(request.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        String token = jwtService.issue(user.getUsername(), user.getRole().name(), user.getDisplayName());
        auditService.record(user.getUsername(), "USER", "LOGIN_SUCCESS", "AppUser",
                String.valueOf(user.getId()), null, http.getRemoteAddr());
        return new LoginResponse(token, "Bearer", jwtService.ttlSeconds(),
                new UserInfo(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole().name()));
    }

    @GetMapping("/me")
    public UserInfo me(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return new UserInfo(principal.getId(), principal.getUsername(), principal.getDisplayName(),
                principal.getRole());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal UserPrincipal principal, HttpServletRequest http) {
        if (principal != null) {
            auditService.record(principal.getUsername(), "USER", "LOGOUT", "AppUser",
                    principal.getUsername(), null, http.getRemoteAddr());
        }
    }
}
