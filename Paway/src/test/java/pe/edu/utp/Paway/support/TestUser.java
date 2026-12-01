package pe.edu.utp.Paway.support;

import jakarta.servlet.http.Cookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

/**
 * A browser for MockMvc tests: it keeps the servlet session and the JWT cookie between requests
 * (see {@link TestUserConfiguration}) and sends a valid CSRF token on every request.
 * Use {@code mvc.perform(get("/cliente").with(user))}.
 */
public final class TestUser implements RequestPostProcessor {
    public static final String ATTRIBUTE = TestUser.class.getName();
    private final MockHttpSession session = new MockHttpSession();
    private Cookie token;

    public MockHttpSession session() { return session; }

    /** The JWT cookie the server set last, or null when signed out. */
    public Cookie token() { return token; }

    public Object getAttribute(String name) { return session.getAttribute(name); }

    void remember(Cookie cookie) { token = cookie.getMaxAge() == 0 ? null : cookie; }

    @Override
    public MockHttpServletRequest postProcessRequest(MockHttpServletRequest request) {
        request.setSession(session);
        if (token != null) request.setCookies(token);
        request.setAttribute(ATTRIBUTE, this);
        return csrf().postProcessRequest(request);
    }
}
