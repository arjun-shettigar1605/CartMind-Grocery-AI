package com.cartmind.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;

@RestController
public class RootController {

    private static final Logger log = LoggerFactory.getLogger(RootController.class);

    private final OAuth2AuthorizedClientService clientService;
    private final String frontendUrl;

    public RootController(OAuth2AuthorizedClientService clientService, 
            @Value("${cartmind.frontend-url}") String frontendUrl) {
        this.clientService = clientService;
        this.frontendUrl = frontendUrl;
    }

    @GetMapping("/")
    public ResponseEntity<String> rootSuccess() {
        return ResponseEntity.ok("Backend is running.");
    }

    @GetMapping("/login/oauth2/code/swiggy")
    public void oauth2Callback(Authentication authentication,
            HttpServletResponse response) throws IOException {
        if (authentication == null) {
            log.warn("Swiggy OAuth2 callback failed: HttpSession authentication is missing.");
            response.sendRedirect(frontendUrl + "/notes?swiggy=session_lost");
            return;
        }
        OAuth2AuthorizedClient client = clientService.loadAuthorizedClient("swiggy-mcp", authentication.getName());
        if (client != null && client.getAccessToken() != null) {
            log.info("Swiggy OAuth2 connected for principal {}", authentication.getName());
            response.sendRedirect(frontendUrl + "/notes?swiggy=connected");
        } else {
            log.warn("Swiggy OAuth2 callback failed: no authorized client stored for {}", authentication.getName());
            response.sendRedirect(frontendUrl + "/notes?swiggy=failed");
        }
    }
}