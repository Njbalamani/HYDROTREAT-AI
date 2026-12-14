package com.hydrotreat.ai.security;

import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.service.DeviceService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class DeviceAuthenticationFilter extends OncePerRequestFilter {

    private final DeviceService deviceService;

    public DeviceAuthenticationFilter(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/ingest/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String deviceKey = request.getHeader("X-Device-Key");
        String deviceSecret = request.getHeader("X-Device-Secret");
        if (deviceKey == null || deviceSecret == null) {
            unauthorized(response, "device_credentials_required",
                    "X-Device-Key and X-Device-Secret headers are required");
            return;
        }
        try {
            Device device = deviceService.authenticate(deviceKey, deviceSecret);
            DevicePrincipal principal = DevicePrincipal.from(device);
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_DEVICE")));
            SecurityContextHolder.getContext().setAuthentication(auth);
            filterChain.doFilter(request, response);
        } catch (DeviceService.DeviceAuthenticationException ex) {
            unauthorized(response, "device_authentication_failed", ex.getMessage());
        }
    }

    private void unauthorized(HttpServletResponse response, String error, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
    }
}
