package pe.edu.utp.techlab_web.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pe.edu.utp.techlab_web.config.JwtConfig;
import pe.edu.utp.techlab_web.config.SecurityConfig;
import pe.edu.utp.techlab_web.controller.PerfilController;

@WebMvcTest(PerfilController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
@TestPropertySource(properties = {
        "app.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.jwt.issuer=https://techlab.local",
        "app.jwt.audience=techlab-api"
})
class PerfilSecurityTests {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserDetailsService users;

    @Test
    void anonimoEsRedirigidoAlLogin() throws Exception {
        mvc.perform(get("/perfil"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void estudianteVeLaVistaPerfil() throws Exception {
        mvc.perform(get("/perfil").with(user("estudiante").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"));
    }

    @Test
    void administradorVeLaVistaPerfil() throws Exception {
        mvc.perform(get("/perfil").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"));
    }
}