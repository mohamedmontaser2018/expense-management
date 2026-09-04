package com.expensemgmt.service;

import com.expensemgmt.dto.auth.TokenResponse;
import com.expensemgmt.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest extends AbstractServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Test
    void loginWithValidCredentialsIssuesAccessAndRefreshTokens() {
        TokenResponse response = authService.login("employee1", "Password123!");
        assertNotNull(response.accessToken());
        assertNotNull(response.refreshToken());
        assertEquals("employee1", response.username());
        assertTrue(response.roles().contains("EMPLOYEE"));
    }

    @Test
    void loginWithWrongPasswordFails() {
        assertThrows(BadCredentialsException.class, () -> authService.login("employee1", "wrong-password"));
    }

    @Test
    void refreshingWithGarbageTokenFails() {
        assertThrows(BadRequestException.class, () -> authService.refresh("not-a-real-token"));
    }
}
