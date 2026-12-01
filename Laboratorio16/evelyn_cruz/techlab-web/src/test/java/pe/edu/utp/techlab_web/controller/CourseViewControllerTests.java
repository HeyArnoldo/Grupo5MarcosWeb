package pe.edu.utp.techlab_web.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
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
import pe.edu.utp.techlab_web.dto.CategoryDto;
import pe.edu.utp.techlab_web.dto.CourseDto;
import pe.edu.utp.techlab_web.dto.CourseInputDto;
import pe.edu.utp.techlab_web.service.CourseService;

@WebMvcTest({ CourseViewController.class })
@Import({ SecurityConfig.class, JwtConfig.class })
@TestPropertySource(properties = {
                "app.jwt.secret-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                "app.jwt.issuer=https://techlab.local",
                "app.jwt.audience=techlab-api"
})
class CourseViewControllerTests {

        @Autowired
        private MockMvc mvc;
        @MockitoBean
        private CourseService service;
        @MockitoBean
        private UserDetailsService users;

        @BeforeEach
        void prepararCategorias() {
                given(service.listarCategorias()).willReturn(List.of(
                                new CategoryDto(2L, "Back-end"),
                                new CategoryDto(1L, "Front-end")));
        }

        @Test
        void formularioNuevoCargaCategorias() throws Exception {
                mvc.perform(get("/cursos/nuevo").with(user("docente").roles("ADMIN")))
                                .andExpect(status().isOk())
                                .andExpect(view().name("cursos/formulario"))
                                .andExpect(model().attributeExists("form"))
                                .andExpect(model().attribute("categorias", hasSize(2)));
        }

        @Test
        void formularioInvalidoMuestraErroresPorCampo() throws Exception {
                mvc.perform(post("/cursos")
                                .with(user("docente").roles("ADMIN"))
                                .with(csrf())
                                .param("titulo", "")
                                .param("horas", "0")
                                .param("categoriaId", ""))
                                .andExpect(status().isOk())
                                .andExpect(view().name("cursos/formulario"))
                                .andExpect(model().attributeHasFieldErrors(
                                                "form", "titulo", "horas", "categoriaId"))
                                .andExpect(model().attribute("categorias", hasSize(2)));
        }

        @Test
        void formularioValidoAplicaPostRedirectGet() throws Exception {
                given(service.crear(any(CourseInputDto.class)))
                                .willReturn(new CourseDto(4L, "Java profesional", 24, 2L, "Back-end"));

                mvc.perform(post("/cursos")
                                .with(user("docente").roles("ADMIN"))
                                .with(csrf())
                                .param("titulo", "Java profesional")
                                .param("horas", "24")
                                .param("categoriaId", "2"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/cursos/4"))
                                .andExpect(flash().attribute(
                                                "mensaje", "Curso registrado correctamente"));
        }
}