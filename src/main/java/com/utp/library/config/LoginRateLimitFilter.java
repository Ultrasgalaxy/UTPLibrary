package com.utp.library.config;

import com.utp.library.model.AccesoResultado;
import com.utp.library.service.AccesoService;
import com.utp.library.service.LoginIntentosService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private final LoginIntentosService intentos;
    private final AccesoService accesos;

    public LoginRateLimitFilter(LoginIntentosService intentos, AccesoService accesos) {
        this.intentos = intentos;
        this.accesos = accesos;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        boolean esIntentoDeAcceso = "POST".equals(request.getMethod())
                && request.getRequestURI().endsWith("/login");
        if (esIntentoDeAcceso && estaBloqueado(request)) {
            accesos.registrar(request.getRemoteAddr(), request.getParameter("username"),
                    AccesoResultado.BLOQUEADO, "Limite de intentos de acceso");
            response.sendRedirect(request.getContextPath() + "/login?bloqueado");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean estaBloqueado(HttpServletRequest request) {
        if (intentos.bloqueado(LoginIntentosService.claveIp(request.getRemoteAddr()))) {
            return true;
        }
        String usuario = request.getParameter("username");
        return usuario != null && !usuario.isBlank()
                && intentos.bloqueado(LoginIntentosService.claveUsuario(usuario));
    }
}
