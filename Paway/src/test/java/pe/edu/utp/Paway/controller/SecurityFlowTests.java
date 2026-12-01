package pe.edu.utp.Paway.controller;

import java.time.Duration;
import java.time.Instant;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import pe.edu.utp.Paway.dto.RegisterForm;
import pe.edu.utp.Paway.security.AccountPrincipal;
import pe.edu.utp.Paway.security.AccountUserDetailsService;
import pe.edu.utp.Paway.security.JwtService;
import pe.edu.utp.Paway.service.AccountService;
import pe.edu.utp.Paway.support.TestAccounts;
import pe.edu.utp.Paway.support.TestUser;
import pe.edu.utp.Paway.support.TestUserConfiguration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Spring Security + JWT: bearer API, cookie-based web flow and role authorization. Runs on the
 * in-memory H2 database (local profile), so it does not need Docker.
 */
@SpringBootTest(properties =
        {"spring.datasource.url=jdbc:h2:mem:securitytests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
                "paway.admin.email=admin@paway.test", "paway.admin.password=admin-test-password"})
@ActiveProfiles("local")
@AutoConfigureMockMvc
@Import(TestUserConfiguration.class)
class SecurityFlowTests {
    private static final String ADMIN_EMAIL = "admin@paway.test";
    private static final String ADMIN_PASSWORD = "admin-test-password";

    @Autowired private MockMvc mvc;
    @Autowired private AccountService accounts;
    @Autowired private AccountUserDetailsService users;
    @Autowired private JwtService jwt;
    @Value("${paway.jwt.secret}") private String secret;

    private String loginBody(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String token(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginBody(email, password))).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private RegisterForm newClient() {
        RegisterForm form = TestAccounts.form();
        accounts.register(form);
        return form;
    }

    @Test
    void apiLoginReturnsABearerTokenWithRoleAndExpiry() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginBody(ADMIN_EMAIL.toUpperCase(), ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800))
                .andExpect(jsonPath("$.role").value("ADMIN"));
        // "username" is accepted as an alias of "email".
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + ADMIN_EMAIL + "\",\"password\":\"" + ADMIN_PASSWORD + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void apiLoginRejectsBadCredentialsAndMalformedBodies() throws Exception {
        RegisterForm client = newClient();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginBody(client.getEmail(), "otra-clave-123"))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginBody("nadie@example.com", "otra-clave-123"))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"\",\"password\":\"\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void bearerTokenOpensProtectedApiAndItsAbsenceGives401() throws Exception {
        RegisterForm client = newClient();
        String token = token(client.getEmail(), TestAccounts.PASSWORD);

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(client.getEmail()))
                .andExpect(jsonPath("$.role").value("CLIENT"))
                .andExpect(jsonPath("$.name").value(client.getFullName()));

        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        mvc.perform(get("/api/me").header("Authorization", "Bearer not-a-jwt")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token + "x")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/envios")).andExpect(status().isUnauthorized());
    }

    @Test
    void anExpiredOrForeignTokenIsRejected() throws Exception {
        RegisterForm client = newClient();
        var principal = users.loadUserByUsername(client.getEmail());
        String expiredToken = jwt.issue((AccountPrincipal) principal, Instant.now().minus(Duration.ofHours(2))).value();
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + expiredToken)).andExpect(status().isUnauthorized());

        JwtService foreign = new JwtService("another-secret-with-more-than-32-bytes-000000", Duration.ofMinutes(5), false);
        String foreignToken = foreign.issue((AccountPrincipal) principal).value();
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + foreignToken)).andExpect(status().isUnauthorized());
    }

    @Test
    void apiAuthorizationDependsOnTheRole() throws Exception {
        RegisterForm client = newClient();
        String clientToken = token(client.getEmail(), TestAccounts.PASSWORD);
        String adminToken = token(ADMIN_EMAIL, ADMIN_PASSWORD);

        mvc.perform(get("/api/envios").header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/envios").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/admin/envios").header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/envios").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        // Public reads stay public.
        mvc.perform(get("/api/v1/destinos/lima/distritos")).andExpect(status().isOk());
    }

    @Test
    void theApiIgnoresTheWebCookieSoItCannotBeForgedCrossSite() throws Exception {
        TestUser admin = new TestUser();
        mvc.perform(post("/login").with(admin).param("email", ADMIN_EMAIL).param("password", ADMIN_PASSWORD))
                .andExpect(redirectedUrl("/admin"));
        mvc.perform(get("/api/me").with(admin)).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousVisitorsAreSentToLoginAndClientsCannotEnterAdmin() throws Exception {
        mvc.perform(get("/admin")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/reclamaciones")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/cliente")).andExpect(redirectedUrl("/login"));

        TestUser client = new TestUser();
        RegisterForm form = newClient();
        mvc.perform(post("/login").with(client).param("email", form.getEmail()).param("password", TestAccounts.PASSWORD))
                .andExpect(redirectedUrl("/cliente"));
        mvc.perform(get("/cliente").with(client)).andExpect(status().isOk());
        mvc.perform(get("/admin").with(client)).andExpect(redirectedUrl("/login"));

        TestUser admin = new TestUser();
        mvc.perform(post("/login").with(admin).param("email", ADMIN_EMAIL).param("password", ADMIN_PASSWORD))
                .andExpect(redirectedUrl("/admin"));
        mvc.perform(get("/admin").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/cliente").with(admin)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void theLoginCookieIsHttpOnlyAndSameSiteLax() throws Exception {
        var response = mvc.perform(post("/login").with(csrf()).param("email", ADMIN_EMAIL)
                .param("password", ADMIN_PASSWORD)).andReturn().getResponse();
        String header = response.getHeader("Set-Cookie");
        assertThat(header).startsWith("paway_token=").contains("HttpOnly").contains("SameSite=Lax").contains("Path=/");
    }

    @Test
    void postsWithoutACsrfTokenAreRejected() throws Exception {
        mvc.perform(post("/login").param("email", ADMIN_EMAIL).param("password", ADMIN_PASSWORD))
                .andExpect(status().isForbidden());
        mvc.perform(post("/cotizar").param("province", "lima")).andExpect(status().isForbidden());
    }
    @Test
    void pagesUseTheBootstrapComponentsAndCarryCsrfTokens() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"homeCarousel\"")));
        mvc.perform(get("/ayuda")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"accordion\"")));
        mvc.perform(get("/cotizar")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-bs-toggle=\"popover\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("needs-validation")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"confirmModal\"")));

        TestUser admin = new TestUser();
        mvc.perform(post("/login").with(admin).param("email", ADMIN_EMAIL).param("password", ADMIN_PASSWORD))
                .andExpect(redirectedUrl("/admin"));
        mvc.perform(get("/admin").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-confirm-form=\"cancel-")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-bs-toggle=\"tooltip\"")));
        mvc.perform(get("/admin/envios/1").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-confirm-form=\"status-form\"")));
        mvc.perform(get("/admin/reclamaciones").with(admin)).andExpect(status().isOk());
    }
}
