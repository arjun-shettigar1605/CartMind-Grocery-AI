package com.cartmind.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import java.util.function.UnaryOperator;


public class EncryptingOAuth2AuthorizedClientService implements OAuth2AuthorizedClientService {

    private final OAuth2AuthorizedClientService delegate;
    private final TextEncryptor encryptor;

    public EncryptingOAuth2AuthorizedClientService(OAuth2AuthorizedClientService delegate, TextEncryptor encryptor) {
        this.delegate = delegate;
        this.encryptor = encryptor;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String registrationId, String principalName) {
        OAuth2AuthorizedClient stored = delegate.loadAuthorizedClient(registrationId, principalName);
        if (stored == null)
            return null;
        return (T) transform(stored, encryptor::decrypt);
    }

    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient client, Authentication principal) {
        delegate.saveAuthorizedClient(transform(client, encryptor::encrypt), principal);
    }

    @Override
    public void removeAuthorizedClient(String registrationId, String principalName) {
        delegate.removeAuthorizedClient(registrationId, principalName);
    }

    private OAuth2AuthorizedClient transform(OAuth2AuthorizedClient c, UnaryOperator<String> fn) {
        OAuth2AccessToken at = c.getAccessToken();
        OAuth2AccessToken newAt = new OAuth2AccessToken(at.getTokenType(), fn.apply(at.getTokenValue()),
                at.getIssuedAt(), at.getExpiresAt(), at.getScopes());

        OAuth2RefreshToken rt = c.getRefreshToken();
        OAuth2RefreshToken newRt = (rt == null) ? null
                : new OAuth2RefreshToken(fn.apply(rt.getTokenValue()), rt.getIssuedAt());

        return new OAuth2AuthorizedClient(c.getClientRegistration(), c.getPrincipalName(), newAt, newRt);
    }
}