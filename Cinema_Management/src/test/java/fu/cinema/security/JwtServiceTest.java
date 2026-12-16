package fu.cinema.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET = "c2VjdXJla2V5MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI=";
    private static final long ONE_HOUR_MS = 3_600_000L;

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", ONE_HOUR_MS);
    }

    @Test
    void generateAndParseTokenShouldPreserveUsernameRoleAndExpiration() {
        String token = jwtService.generateToken("admin", "ROLE_ADMIN");

        assertNotNull(token);
        assertEquals("admin", jwtService.extractUsername(token));
        assertEquals("ROLE_ADMIN", jwtService.extractRole(token));
        assertTrue(jwtService.extractExpiration(token).after(new Date()));
        assertEquals(ONE_HOUR_MS, jwtService.getExpirationTime());
    }

    @Test
    void isTokenValidShouldReturnTrueForMatchingUserAndFalseForDifferentUser() {
        String token = jwtService.generateToken("customer01", "ROLE_CUSTOMER");
        UserDetails matchingUser = new User("customer01", "pass", Collections.emptyList());
        UserDetails otherUser = new User("customer02", "pass", Collections.emptyList());

        assertTrue(jwtService.isTokenValid(token, matchingUser));
        assertFalse(jwtService.isTokenValid(token, otherUser));
    }

    @Test
    void expiredTokenShouldThrowExpiredJwtException() {
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", -1_000L);
        String expiredToken = jwtService.generateToken("customer01", "ROLE_CUSTOMER");

        assertThrows(ExpiredJwtException.class, () -> jwtService.extractUsername(expiredToken));
    }

    @Test
    void tamperedTokenShouldThrowJwtException() {
        String token = jwtService.generateToken("customer01", "ROLE_CUSTOMER");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThrows(JwtException.class, () -> jwtService.extractUsername(tampered));
    }
}
