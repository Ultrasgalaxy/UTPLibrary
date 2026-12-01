package com.utp.library.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.utp.library.model.Acceso;
import com.utp.library.model.AccesoResultado;
import com.utp.library.model.Usuario;
import com.utp.library.model.UsuarioTipo;
import com.utp.library.repository.AccesoRepository;
import com.utp.library.repository.UsuarioRepository;
import com.utp.library.service.LoginIntentosService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoginSeguridadTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private AccesoRepository accesoRepository;

    @Autowired
    private LoginIntentosService intentos;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Usuario usuarioDePrueba;

    @AfterEach
    void limpiar() {
        if (usuarioDePrueba != null && usuarioDePrueba.getId() != null) {
            usuarioRepository.deleteById(usuarioDePrueba.getId());
            usuarioDePrueba = null;
        }
        intentos.limpiar();
    }

    @Test
    void refuerzaLaContrasenaAlIniciarSesion() throws Exception {
        String correo = "refuerzo.test@utp.edu.pe";
        String clave = "ClaveDePrueba123";
        String hashDebil = new BCryptPasswordEncoder(10).encode(clave);
        usuarioDePrueba = usuarioRepository.save(new Usuario("U-TEST-REFUERZO", "Usuario de prueba",
                correo, hashDebil, UsuarioTipo.ALUMNO));

        mockMvc.perform(post("/login").param("username", correo).param("password", clave).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));

        String hashActualizado = usuarioRepository.findByCorreo(correo).orElseThrow().getContrasena();
        assertNotEquals(hashDebil, hashActualizado,
                "La contraseña debía rehashearse con la fuerza nueva al iniciar sesión");
        assertEquals("12", hashActualizado.substring(4, 6), "El hash debe quedar con cost 12");
        assertTrue(passwordEncoder.matches(clave, hashActualizado),
                "La contraseña debe seguir coincidiendo tras el rehasheo");
        assertFalse(passwordEncoder.upgradeEncoding(hashActualizado),
                "El hash guardado ya no admite un refuerzo posterior");
    }

    @Test
    void registraLosIntentosFallidosYExitosos() throws Exception {
        String ip = "10.77.88.99";

        mockMvc.perform(sesion("inexistente@utp.edu.pe", "clave-mala-1", ip))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
        assertTrue(existeAcceso(ip, "inexistente@utp.edu.pe", AccesoResultado.FALLIDO),
                "El intento fallido debe quedar registrado");

        mockMvc.perform(sesion("alumno12345", "alumno123", ip))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"));
        assertTrue(existeAcceso(ip, "alumno12345", AccesoResultado.EXITOSO),
                "El acceso exitoso debe quedar registrado");
    }

    @Test
    void registraLosAccesosBloqueados() throws Exception {
        String ip = "10.77.88.100";

        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(sesion("atacante@utp.edu.pe", "clave-mala-" + i, ip))
                    .andExpect(redirectedUrl("/login?error"));
        }

        mockMvc.perform(sesion("atacante@utp.edu.pe", "clave-final", ip))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?bloqueado"));

        assertTrue(existeAcceso(ip, "atacante@utp.edu.pe", AccesoResultado.BLOQUEADO),
                "El acceso detenido por el límite debe quedar registrado");
    }

    private boolean existeAcceso(String ip, String usuario, AccesoResultado resultado) {
        List<Acceso> accesos = accesoRepository.findAll();
        return accesos.stream().anyMatch(acceso ->
                ip.equals(acceso.getIp())
                        && usuario.equals(acceso.getUsuario())
                        && acceso.getResultado() == resultado);
    }

    private MockHttpServletRequestBuilder sesion(String usuario, String clave, String ip) {
        return post("/login")
                .param("username", usuario)
                .param("password", clave)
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
