package com.utp.library.config;

import com.utp.library.model.AccesoResultado;
import com.utp.library.model.Usuario;
import com.utp.library.repository.UsuarioRepository;
import com.utp.library.service.AccesoService;
import com.utp.library.service.LoginIntentosService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AuthenticationSuccessHandler authenticationSuccessHandler,
                                                   AuthenticationFailureHandler authenticationFailureHandler,
                                                   LoginRateLimitFilter loginRateLimitFilter) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/img/**", "/images/**",
                                "/favicon.ico", "/robots.txt", "/error").permitAll()
                        .requestMatchers("/login").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .headers(headers -> headers
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000)))
                .sessionManagement(session -> session
                        .sessionFixation(fixation -> fixation.migrateSession()))
                .addFilterBefore(loginRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .successHandler(authenticationSuccessHandler)
                        .failureHandler(authenticationFailureHandler)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID"));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public UserDetailsPasswordService userDetailsPasswordService(UsuarioRepository usuarioRepository) {
        return (userDetails, nuevaContrasena) -> {
            usuarioRepository.findByCorreo(userDetails.getUsername()).ifPresent(usuario -> {
                usuario.setContrasena(nuevaContrasena);
                usuarioRepository.save(usuario);
            });
            return userDetails;
        };
    }

    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarioRepository) {
        return username -> {
            Usuario usuario = usuarioRepository.findByCorreo(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));
            return new User(usuario.getCorreo(), usuario.getContrasena(),
                    List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getTipo().name())));
        };
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler(LoginIntentosService intentos,
                                                                    AccesoService accesos) {
        return new AuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                                Authentication authentication) throws java.io.IOException {
                intentos.registrarExito(LoginIntentosService.claveIp(request.getRemoteAddr()));
                String usuario = request.getParameter("username");
                if (usuario != null && !usuario.isBlank()) {
                    intentos.registrarExito(LoginIntentosService.claveUsuario(usuario));
                }
                accesos.registrar(request.getRemoteAddr(), usuario, AccesoResultado.EXITOSO, null);
                boolean esAdmin = authentication.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                response.sendRedirect(request.getContextPath() + (esAdmin ? "/admin" : "/catalog"));
            }
        };
    }

    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler(LoginIntentosService intentos,
                                                                    AccesoService accesos) {
        return (request, response, exception) -> {
            intentos.registrarFallo(LoginIntentosService.claveIp(request.getRemoteAddr()));
            String usuario = request.getParameter("username");
            if (usuario != null && !usuario.isBlank()) {
                intentos.registrarFallo(LoginIntentosService.claveUsuario(usuario));
            }
            accesos.registrar(request.getRemoteAddr(), usuario, AccesoResultado.FALLIDO,
                    exception.getClass().getSimpleName());
            response.sendRedirect(request.getContextPath() + "/login?error");
        };
    }
}