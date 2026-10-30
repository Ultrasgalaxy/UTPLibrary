package com.utp.library.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ejemplares")
public class Ejemplar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EjemplarEstado estado;

    @ManyToOne(optional = false)
    @JoinColumn(name = "libro_id")
    private Libro libro;

    protected Ejemplar() {
    }

    public Ejemplar(String codigo, Libro libro, EjemplarEstado estado) {
        this.codigo = codigo;
        this.libro = libro;
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public EjemplarEstado getEstado() {
        return estado;
    }

    public Libro getLibro() {
        return libro;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public void setEstado(EjemplarEstado estado) {
        this.estado = estado;
    }

    public void setLibro(Libro libro) {
        this.libro = libro;
    }
}