package com.cartmind;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import com.cartmind.security.JwtTokenProvider;


class JwtTokenProviderTest {
    private static final String SECRET = "0123456789abcdef".repeat(4);

    @Test
    void generatesTokenAndReadsEmailBack() {
        JwtTokenProvider provider = new JwtTokenProvider(SECRET, 60_000);
        String token = provider.generateToken("a@b.com");
        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getEmailFromToken(token)).isEqualTo("a@b.com");
    }

    @Test
    void rejectsExpiredToken() {
        JwtTokenProvider provider = new JwtTokenProvider(SECRET, -1_000);
        assertThat(provider.validateToken(provider.generateToken("a@b.com"))).isFalse();
    }

    @Test
    void rejectsTamperedAndForeignTokens() {
        JwtTokenProvider provider = new JwtTokenProvider(SECRET, 60_000);
        JwtTokenProvider other = new JwtTokenProvider("fedcba9876543210".repeat(4), 60_000);
        String token = provider.generateToken("a@b.com");
        assertThat(provider.validateToken(token + "x")).isFalse();
        assertThat(provider.validateToken(other.generateToken("a@b.com"))).isFalse();
    }
}