package com.utp.library.service;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LoginIntentosService {

    private static final class Registro {
        private int intentos;
        private long ultimoIntento;
        private long bloqueadoHasta;
    }

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final int maxIntentos;
    private final long ventanaMs;

    public LoginIntentosService(@Value("${app.login.max-intentos:5}") int maxIntentos,
                                @Value("${app.login.ventana-minutos:15}") int ventanaMinutos) {
        this.maxIntentos = maxIntentos;
        this.ventanaMs = ventanaMinutos * 60_000L;
    }

    public static String claveIp(String ip) {
        return "ip:" + ip;
    }

    public static String claveUsuario(String usuario) {
        return "usr:" + usuario.toLowerCase(Locale.ROOT);
    }

    public boolean bloqueado(String clave) {
        Registro registro = registros.get(clave);
        if (registro == null) {
            return false;
        }
        synchronized (registro) {
            long ahora = System.currentTimeMillis();
            if (registro.bloqueadoHasta > 0) {
                if (ahora >= registro.bloqueadoHasta) {
                    registros.remove(clave);
                    return false;
                }
                return true;
            }
            if (ahora - registro.ultimoIntento > ventanaMs) {
                registros.remove(clave);
            }
            return false;
        }
    }

    public void registrarFallo(String clave) {
        Registro registro = registros.computeIfAbsent(clave, claveNueva -> new Registro());
        synchronized (registro) {
            long ahora = System.currentTimeMillis();
            if (ahora - registro.ultimoIntento > ventanaMs) {
                registro.intentos = 0;
                registro.bloqueadoHasta = 0;
            }
            registro.ultimoIntento = ahora;
            registro.intentos++;
            if (registro.intentos >= maxIntentos) {
                registro.bloqueadoHasta = ahora + ventanaMs;
            }
        }
    }

    public void registrarExito(String clave) {
        registros.remove(clave);
    }

    public void limpiar() {
        registros.clear();
    }
}
