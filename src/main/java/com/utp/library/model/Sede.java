package com.utp.library.model;

/**
 * Sedes universitarias habilitadas para la recogida física de un préstamo.
 */
public enum Sede {

    LIMA_NORTE("Lima Norte"),
    LIMA_CENTRO("Lima Centro"),
    LIMA_SUR("Lima Sur"),
    LIMA_ESTE("Lima Este"),
    SAN_JUAN_DE_LURIGANCHO("San Juan de Lurigancho"),
    AREQUIPA("Arequipa"),
    CHICLAYO("Chiclayo"),
    TRUJILLO("Trujillo"),
    HUANCAYO("Huancayo"),
    ICA("Ica"),
    PIURA("Piura");

    private final String nombre;

    Sede(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }
}
