package com.cartmind.config;

import com.cartmind.security.EncryptingOAuth2AuthorizedClientService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.oauth2.client.JdbcOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.jdbc.core.JdbcOperations;


@Configuration
public class OAuth2ClientConfig {

    @Bean
    public OAuth2AuthorizedClientService authorizedClientService(
            JdbcOperations jdbcOperations,
            ClientRegistrationRepository registrations,
            @Value("${cartmind.security.token-encryption-key}") String key,
            @Value("${cartmind.security.token-encryption-salt}") String salt) {

        OAuth2AuthorizedClientService jdbcService = new JdbcOAuth2AuthorizedClientService(jdbcOperations,
                registrations);
        return new EncryptingOAuth2AuthorizedClientService(jdbcService, Encryptors.delux(key, salt));
    }
}