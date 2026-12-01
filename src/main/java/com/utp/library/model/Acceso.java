package com.utp.library.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "accesos")
public class Acceso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private String usuario;

    @Column(nullable = false)
    private String ip;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccesoResultado resultado;

    @Column
    private String detalle;

    @Column(nullable = false)
    private LocalDateTime momento;

    protected Acceso() {
    }

    public Acceso(String usuario, String ip, AccesoResultado resultado, String detalle) {
        this.usuario = usuario;
        this.ip = ip;
        this.resultado = resultado;
        this.detalle = detalle;
        this.momento = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getIp() {
        return ip;
    }

    public AccesoResultado getResultado() {
        return resultado;
    }

    public String getDetalle() {
        return detalle;
    }

    public LocalDateTime getMomento() {
        return momento;
    }
}
