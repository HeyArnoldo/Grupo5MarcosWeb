package pe.edu.utp.techlab_web.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import pe.edu.utp.techlab_web.config.JwtConfig;
import pe.edu.utp.techlab_web.config.SecurityConfig;
import pe.edu.utp.techlab_web.controller.CourseController;
import pe.edu.utp.techlab_web.service.CourseService;

@WebMvcTest(CourseController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
@TestPropertySource(properties = {
        "app.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.jwt.issuer=https://techlab.local",
        "app.jwt.audience=techlab-api"
})
class ApiSecurityTests {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CourseService service;
    @MockitoBean
    private UserDetailsService users;

    private static RequestPostProcessor user() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void apiSinTokenResponde401() throws Exception {
        mvc.perform(get("/api/v1/cursos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void basicYaNoAutenticaLaApi() throws Exception {
        mvc.perform(get("/api/v1/cursos").with(httpBasic("estudiante", "cualquiera")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioConTokenConsultaCursos() throws Exception {
        mvc.perform(get("/api/v1/cursos").with(user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void usuarioNoPuedeEscribirEnLaApi() throws Exception {
        mvc.perform(post("/api/v1/cursos").with(user())
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorSuperaLaSeguridadYRecibe400PorValidacion() throws Exception {
        mvc.perform(post("/api/v1/cursos").with(admin())
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}