package com.utp.library.service;

import com.utp.library.model.Acceso;
import com.utp.library.model.AccesoResultado;
import com.utp.library.repository.AccesoRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AccesoService {

    private static final Logger log = LoggerFactory.getLogger(AccesoService.class);
    private static final int LIMITE_TEXTO = 255;

    private final AccesoRepository accesoRepository;

    public AccesoService(AccesoRepository accesoRepository) {
        this.accesoRepository = accesoRepository;
    }

    public void registrar(String ip, String usuario, AccesoResultado resultado, String detalle) {
        try {
            String usuarioLimpio = limpiar(usuario);
            String ipLimpia = limpiar(ip) == null ? "desconocida" : limpiar(ip);
            accesoRepository.save(new Acceso(usuarioLimpio, ipLimpia, resultado, limpiar(detalle)));
        } catch (RuntimeException ex) {
            log.warn("No se pudo registrar el acceso de {} desde {} ({}): {}",
                    usuario, ip, resultado, ex.getMessage());
        }
    }

    public List<Acceso> recientes() {
        return accesoRepository.findTop50ByOrderByMomentoDesc();
    }

    private String limpiar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim().substring(0, Math.min(texto.trim().length(), LIMITE_TEXTO));
    }
}
