package com.cartmind.controller;
import com.cartmind.service.SwiggyConnectionService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/cart")
public class SwiggyConnectionController {

    private final SwiggyConnectionService connectionService;

    public SwiggyConnectionController(SwiggyConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @GetMapping("/swiggy-status")
    public Map<String, Object> status(Authentication authentication) {
        var status = connectionService.getStatus(authentication.getName());
        return Map.of("connected", status == SwiggyConnectionService.Status.CONNECTED,
                "status", status.name());
    }

    @PostMapping("/swiggy-session")
    public ResponseEntity<Void> prepareSession(Authentication authentication, HttpServletRequest request) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        request.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return ResponseEntity.noContent().build();
    }
}
