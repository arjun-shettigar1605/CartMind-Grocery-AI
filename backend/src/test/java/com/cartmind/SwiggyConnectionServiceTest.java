package com.cartmind;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import java.time.Instant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.cartmind.exception.SwiggyConnectionException;
import com.cartmind.service.SwiggyConnectionService;


@ExtendWith(MockitoExtension.class)
class SwiggyConnectionServiceTest {

    @Mock
    OAuth2AuthorizedClientService clientService;
    @InjectMocks
    SwiggyConnectionService service;

    private void givenTokenExpiring(Instant expiresAt) {
        OAuth2AccessToken token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "tok",
                expiresAt.minusSeconds(3600), expiresAt);
        OAuth2AuthorizedClient client = mock(OAuth2AuthorizedClient.class);
        when(client.getAccessToken()).thenReturn(token);
        doReturn(client).when(clientService).loadAuthorizedClient("swiggy-mcp", "a@b.com");
    }

    @Test
    void notConnectedWhenNoClientStored() {
        assertThat(service.getStatus("a@b.com")).isEqualTo(SwiggyConnectionService.Status.NOT_CONNECTED);
    }

    @Test
    void connectedWhenTokenStillValid() {
        givenTokenExpiring(Instant.now().plusSeconds(600));
        assertThat(service.getStatus("a@b.com")).isEqualTo(SwiggyConnectionService.Status.CONNECTED);
    }

    @Test
    void expiredTokenIsReportedAndRejected() {
        givenTokenExpiring(Instant.now().minusSeconds(10));
        assertThat(service.getStatus("a@b.com")).isEqualTo(SwiggyConnectionService.Status.EXPIRED);
        assertThatThrownBy(() -> service.requireAccessToken("a@b.com"))
                .isInstanceOf(SwiggyConnectionException.class)
                .extracting("code").isEqualTo("SWIGGY_TOKEN_EXPIRED");
    }
}