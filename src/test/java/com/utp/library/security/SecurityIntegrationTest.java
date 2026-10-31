package com.utp.library.security;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anonymousUserIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void adminLoginRedirectsToAdminPanel() throws Exception {
        mockMvc.perform(formLogin("/login").user("administrador12345").password("admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void studentLoginRedirectsToCatalog() throws Exception {
        mockMvc.perform(formLogin("/login").user("alumno12345").password("alumno123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));
    }

    @Test
    void studentCannotAccessAdminPanel() throws Exception {
        mockMvc.perform(get("/admin").with(user("alumno").roles("ALUMNO")))
                .andExpect(status().isForbidden());
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void logoutRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/logout").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/logout").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void studentCanMonitorOwnRequestsFromProfile() throws Exception {
        MockHttpSession session = loginAs("alumno12345", "alumno123");

        mockMvc.perform(get("/perfil").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mis solicitudes")))
                .andExpect(content().string(containsString("S-1001")))
                .andExpect(content().string(containsString("/solicitudes/S-1001/cancelar")));
    }

    @Test
    void studentCanCancelOwnPendingRequest() throws Exception {
        MockHttpSession session = loginAs("alumno12345", "alumno123");

        mockMvc.perform(post("/solicitudes/S-1004/cancelar").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil#solicitudes"))
                .andExpect(flash().attribute("exito", containsString("cancelada correctamente")));

        mockMvc.perform(get("/perfil").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cancelada")));
    }

    @Test
    void studentCannotCancelAnotherUsersRequest() throws Exception {
        MockHttpSession session = loginAs("alumno12345", "alumno123");

        mockMvc.perform(post("/solicitudes/S-1002/cancelar").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil#solicitudes"))
                .andExpect(flash().attribute("error", containsString("no te pertenece")));
    }

    @Test
    void adminCannotCancelRequestsFromProfile() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(post("/solicitudes/S-1001/cancelar").session(session).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCanDownloadOwnReservationComprobante() throws Exception {
        MockHttpSession session = loginAs("alumno12345", "alumno123");

        mockMvc.perform(get("/solicitudes/S-1001/comprobante").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void studentCannotDownloadAnotherUsersReservationComprobante() throws Exception {
        MockHttpSession session = loginAs("alumno12345", "alumno123");

        mockMvc.perform(get("/solicitudes/S-1002/comprobante").session(session))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        return (MockHttpSession) mockMvc.perform(formLogin("/login").user(username).password(password))
                .andReturn()
                .getRequest()
                .getSession(false);
    }
}
