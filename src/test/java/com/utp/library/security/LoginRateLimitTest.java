package com.utp.library.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.utp.library.service.LoginIntentosService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoginRateLimitTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoginIntentosService intentos;

    @AfterEach
    void limpiarIntentos() {
        intentos.limpiar();
    }

    @Test
    void bloqueaElAccesoTrasCincoIntentosFallidos() throws Exception {
        String ip = "10.99.88.77";

        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(sesionFallida("atacante@utp.edu.pe", "clave-mala-" + i, ip))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error"));
        }

        mockMvc.perform(sesionFallida("atacante@utp.edu.pe", "otra-clave", ip))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?bloqueado"));

        mockMvc.perform(sesionFallida("alumno12345", "alumno123", ip))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?bloqueado"));
    }

    @Test
    void bloqueaElAccesoAlUsuarioAunqueCambieDeIp() throws Exception {
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(sesionFallida("usuario-bloqueado@utp.edu.pe", "clave-mala-" + i,
                            "10.99.88." + (10 + i)))
                    .andExpect(redirectedUrl("/login?error"));
        }

        mockMvc.perform(sesionFallida("usuario-bloqueado@utp.edu.pe", "clave-cualquiera", "10.99.88.99"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?bloqueado"));
    }

    @Test
    void unIntentoValidoReiniciaElContador() throws Exception {
        String ip = "10.99.88.78";

        for (int i = 1; i <= 4; i++) {
            mockMvc.perform(sesionFallida("primer-usuario@utp.edu.pe", "clave-mala-" + i, ip))
                    .andExpect(redirectedUrl("/login?error"));
        }

        mockMvc.perform(sesionCorrecta(ip))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));

        for (int i = 1; i <= 4; i++) {
            mockMvc.perform(sesionFallida("segundo-usuario@utp.edu.pe", "clave-mala-" + i, ip))
                    .andExpect(redirectedUrl("/login?error"));
        }
    }

    private MockHttpServletRequestBuilder sesionFallida(String usuario, String clave, String ip) {
        return post("/login")
                .param("username", usuario)
                .param("password", clave)
                .with(csrf())
                .with(enEsaIp(ip));
    }

    private MockHttpServletRequestBuilder sesionCorrecta(String ip) {
        return post("/login")
                .param("username", "alumno12345")
                .param("password", "alumno123")
                .with(csrf())
                .with(enEsaIp(ip));
    }

    private RequestPostProcessor enEsaIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }
}
