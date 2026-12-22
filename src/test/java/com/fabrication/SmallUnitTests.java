package com.fabrication;

import com.fabrication.security.RateLimitFilter;
import com.fabrication.util.Slugs;
import com.fabrication.validation.PhoneValidator;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmallUnitTests {

    @Test
    void phoneValidatorAcceptsNormalNumbersAndRejectsLetters() {
        PhoneValidator v = new PhoneValidator();
        assertTrue(v.isValid("+91 98765 43210", null));
        assertTrue(v.isValid("(020) 2553-1234", null));
        assertTrue(v.isValid("", null));
        assertFalse(v.isValid("call me", null));
        assertFalse(v.isValid("123", null));
    }

    @Test
    void slugsAreUrlSafe() {
        assertEquals("fire-safety-and-fire-fighting-systems", Slugs.of("Fire safety & fire-fighting systems"));
        assertEquals("2d-drawings", Slugs.of("2D drawings"));
        assertEquals("item", Slugs.of("???"));
    }

    @Test
    void rateLimitFilterBlocksTheThirdAttemptWithin10Minutes() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(2);
        int[] statuses = new int[3];
        for (int i = 0; i < 3; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, new MockFilterChain());
            statuses[i] = res.getStatus();
        }
        assertEquals(200, statuses[0]);
        assertEquals(200, statuses[1]);
        assertEquals(429, statuses[2]);
    }

    @Test
    void rateLimitFilterIgnoresOtherPaths() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(1);
        for (int i = 0; i < 5; i++) {
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(new MockHttpServletRequest("POST", "/api/customer/enquiries"), res, new MockFilterChain());
            assertEquals(200, res.getStatus());
        }
    }
}
