package com.utp.library.admin;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminPanelIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void studentCannotManageRequests() throws Exception {
        mockMvc.perform(post("/admin/solicitudes/S-1005/aprobar")
                        .with(user("alumno").roles("ALUMNO")).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/prestamos/P-1042/devolver")
                        .with(user("alumno").roles("ALUMNO")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminApprovesDeliversAndValidatesRequests() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(post("/admin/solicitudes/S-1005/aprobar").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin#solicitudes"))
                .andExpect(flash().attribute("adminOk", containsString("aprobada")));

        mockMvc.perform(post("/admin/solicitudes/S-1005/aprobar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminError", containsString("pendientes")));

        mockMvc.perform(post("/admin/solicitudes/S-1005/entregar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminOk", containsString("Préstamo registrado")));

        mockMvc.perform(post("/admin/solicitudes/S-1005/entregar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminError", containsString("entregar solicitudes aprobadas")));

        mockMvc.perform(post("/admin/solicitudes/S-1006/rechazar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminOk", containsString("rechazada")));

        mockMvc.perform(post("/admin/solicitudes/S-1006/rechazar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminError", containsString("rechazar solicitudes")));
    }

    @Test
    void adminRegistersLoanReturn() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(post("/admin/prestamos/P-1042/devolver").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin#loans"))
                .andExpect(flash().attribute("adminOk", containsString("devuelto")));

        mockMvc.perform(post("/admin/prestamos/P-1042/devolver").session(session).with(csrf()))
                .andExpect(flash().attribute("adminError", containsString("ya fue devuelto")));
    }

    @Test
    void adminManagesInventoryInRealTime() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(post("/admin/libros/B-013/ejemplares").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin#inventory"))
                .andExpect(flash().attribute("adminOk", containsString("Ejemplar añadido")));

        mockMvc.perform(post("/admin/libros/B-013/ejemplares/eliminar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminOk", containsString("Ejemplar eliminado")));

        mockMvc.perform(post("/admin/libros/B-013/ejemplares/eliminar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminOk", containsString("Ejemplar eliminado")));

        mockMvc.perform(post("/admin/libros/B-013/ejemplares/eliminar").session(session).with(csrf()))
                .andExpect(flash().attribute("adminError", containsString("al menos un ejemplar")));

        mockMvc.perform(post("/admin/libros/B-013/ejemplares").session(session).with(csrf()))
                .andExpect(flash().attribute("adminOk", containsString("Ejemplar añadido")));
    }

    @Test
    void adminPanelShowsRealTimeManagementSections() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(get("/admin").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestión de solicitudes")))
                .andExpect(content().string(containsString("Pendientes de aprobación")))
                .andExpect(content().string(containsString("/admin/solicitudes/S-1001/aprobar")))
                .andExpect(content().string(containsString("Aprobadas — por entregar")))
                .andExpect(content().string(containsString("Historial de solicitudes")))
                .andExpect(content().string(containsString("Devolución prevista")))
                .andExpect(content().string(containsString("/admin/prestamos/")))
                .andExpect(content().string(containsString("Ejemplares:")))
                .andExpect(content().string(containsString("Administradores")));
    }

    @Test
    void studentCannotCreateProfiles() throws Exception {
        mockMvc.perform(post("/admin/usuarios/crear")
                        .with(user("alumno").roles("ALUMNO")).with(csrf())
                        .param("nombre", "Intruso")
                        .param("usuario", "intruso@utp.edu.pe")
                        .param("contrasena", "secreta123")
                        .param("tipo", "ADMIN"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCreatesProfileWithChosenRoleAndCredentials() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(post("/admin/usuarios/crear").session(session).with(csrf())
                        .param("nombre", "Ana Torres")
                        .param("usuario", "ana.torres@utp.edu.pe")
                        .param("contrasena", "claveAna123")
                        .param("tipo", "ALUMNO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin#users"))
                .andExpect(flash().attribute("adminOk", containsString("creado")));

        mockMvc.perform(formLogin("/login").user("ana.torres@utp.edu.pe").password("claveAna123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));

        mockMvc.perform(post("/admin/usuarios/crear").session(session).with(csrf())
                        .param("nombre", "Luis Ramos")
                        .param("usuario", "luis.ramos@utp.edu.pe")
                        .param("contrasena", "claveLuis123")
                        .param("tipo", "ADMIN"))
                .andExpect(flash().attribute("adminOk", containsString("creado")));

        MockHttpSession nuevoAdmin = loginAs("luis.ramos@utp.edu.pe", "claveLuis123");
        mockMvc.perform(get("/admin").session(nuevoAdmin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Usuarios registrados")))
                .andExpect(content().string(containsString("/admin/usuarios/crear")));
    }

    @Test
    void adminCreationValidatesCredentialsAndRole() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(post("/admin/usuarios/crear").session(session).with(csrf())
                        .param("nombre", "Repetido")
                        .param("usuario", "alumno12345")
                        .param("contrasena", "claveRepetida")
                        .param("tipo", "ALUMNO"))
                .andExpect(flash().attribute("adminError", containsString("Ya existe")));

        mockMvc.perform(post("/admin/usuarios/crear").session(session).with(csrf())
                        .param("nombre", "Corto")
                        .param("usuario", "corto@utp.edu.pe")
                        .param("contrasena", "1234567")
                        .param("tipo", "ALUMNO"))
                .andExpect(flash().attribute("adminError", containsString("8 caracteres")));

        mockMvc.perform(post("/admin/usuarios/crear").session(session).with(csrf())
                        .param("nombre", "Sin Rol")
                        .param("usuario", "sinrol@utp.edu.pe")
                        .param("contrasena", "claveSinRol")
                        .param("tipo", "SUPERVISOR"))
                .andExpect(flash().attribute("adminError", containsString("rol")));

        mockMvc.perform(post("/admin/usuarios/crear").session(session).with(csrf())
                        .param("nombre", "   ")
                        .param("usuario", "sinnombre@utp.edu.pe")
                        .param("contrasena", "claveSinNombre")
                        .param("tipo", "DOCENTE"))
                .andExpect(flash().attribute("adminError", containsString("obligatorio")));
    }

    @Test
    void adminPanelShowsProfileCreationForm() throws Exception {
        MockHttpSession session = loginAs("administrador12345", "admin123");

        mockMvc.perform(get("/admin").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Crear perfil")))
                .andExpect(content().string(containsString("/admin/usuarios/crear")))
                .andExpect(content().string(containsString("Crear nuevo perfil")))
                .andExpect(content().string(containsString("Rol y permisos")));
    }

    @Test
    void adminProfileDoesNotShowMyRequestsTab() throws Exception {
        MockHttpSession admin = loginAs("administrador12345", "admin123");

        mockMvc.perform(get("/perfil").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Mis solicitudes"))))
                .andExpect(content().string(not(containsString("solicitudes-tab"))))
                .andExpect(content().string(containsString("Datos universitarios")))
                .andExpect(content().string(containsString("panel de administración")));

        MockHttpSession alumno = loginAs("alumno12345", "alumno123");

        mockMvc.perform(get("/perfil").session(alumno))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mis solicitudes")))
                .andExpect(content().string(containsString("solicitudes-tab")));
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        return (MockHttpSession) mockMvc.perform(formLogin("/login").user(username).password(password))
                .andReturn()
                .getRequest()
                .getSession(false);
    }
}
