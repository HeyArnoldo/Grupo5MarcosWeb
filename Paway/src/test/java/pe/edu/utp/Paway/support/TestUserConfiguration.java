package pe.edu.utp.Paway.support;

import jakarta.servlet.http.Cookie;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;

import pe.edu.utp.Paway.security.AuthCookie;

/** After every MockMvc call, copies the JWT cookie set (or cleared) by the response into the {@link TestUser}. */
@TestConfiguration(proxyBeanMethods = false)
public class TestUserConfiguration {
    @Bean
    MockMvcBuilderCustomizer rememberJwtCookie() {
        return builder -> builder.alwaysDo(result -> {
            if (result.getRequest().getAttribute(TestUser.ATTRIBUTE) instanceof TestUser user) {
                Cookie cookie = result.getResponse().getCookie(AuthCookie.NAME);
                if (cookie != null) user.remember(cookie);
            }
        });
    }
}
