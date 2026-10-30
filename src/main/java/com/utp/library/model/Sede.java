package com.utp.library.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Sedes universitarias habilitadas para la recogida física de un préstamo.
 * Los horarios corresponden a los publicados por la Biblioteca UTP para cada campus.
 */
public enum Sede {

    LIMA_CENTRO("Lima Centro", h(14, 0, 22, 0), h(14, 0, 22, 0), null),
    LIMA_NORTE("Lima Norte", h(8, 0, 22, 0), h(8, 0, 22, 0), null),
    LIMA_SUR("Lima Sur", h(8, 0, 22, 0), h(8, 0, 22, 0), null),
    LIMA_ESTE("Lima Este - SJL", h(8, 0, 21, 30), h(8, 0, 21, 30), null),
    LIMA_ESTE_ATE("Lima Este - Ate", h(8, 0, 22, 0), h(8, 0, 22, 0), null),
    AREQUIPA("Arequipa", h(7, 0, 21, 0), h(7, 0, 21, 0), h(7, 30, 14, 0)),
    CHICLAYO("Chiclayo", h(8, 0, 22, 0), h(8, 0, 22, 0), h(8, 0, 13, 0)),
    CHIMBOTE("Chimbote", h(8, 0, 22, 0), h(8, 0, 22, 0), h(8, 0, 13, 0)),
    HUANCAYO("Huancayo", h(8, 0, 22, 0), h(8, 0, 22, 0), h(8, 0, 12, 0)),
    ICA("Ica", h(8, 0, 22, 0), h(8, 0, 22, 0), h(8, 0, 12, 0)),
    PIURA("Piura", h(8, 0, 22, 0), h(8, 0, 22, 0), h(9, 0, 13, 0)),
    TRUJILLO("Trujillo", h(8, 0, 22, 0), h(8, 0, 22, 0), null);

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final String nombre;
    private final Horario semana;
    private final Horario sabado;
    private final Horario domingo;

    Sede(String nombre, Horario semana, Horario sabado, Horario domingo) {
        this.nombre = nombre;
        this.semana = semana;
        this.sabado = sabado;
        this.domingo = domingo;
    }

    public String getNombre() {
        return nombre;
    }

    public Horario horario(DayOfWeek dia) {
        return switch (dia) {
            case SATURDAY -> sabado;
            case SUNDAY -> domingo;
            default -> semana;
        };
    }

    public boolean atiende(DayOfWeek dia) {
        return horario(dia) != null;
    }

    public String getSemanaApertura() {
        return semana.apertura().format(FORMATO_HORA);
    }

    public String getSemanaCierre() {
        return semana.cierre().format(FORMATO_HORA);
    }

    public String getSabadoApertura() {
        return sabado.apertura().format(FORMATO_HORA);
    }

    public String getSabadoCierre() {
        return sabado.cierre().format(FORMATO_HORA);
    }

    public String getDomingoApertura() {
        return domingo != null ? domingo.apertura().format(FORMATO_HORA) : "";
    }

    public String getDomingoCierre() {
        return domingo != null ? domingo.cierre().format(FORMATO_HORA) : "";
    }

    /**
     * Texto legible con todos los días de atención de la sede.
     */
    public String getHorarioTexto() {
        List<String> partes = new ArrayList<>();
        partes.add("Lun a vie " + getSemanaApertura() + "–" + getSemanaCierre());
        partes.add("Sáb " + getSabadoApertura() + "–" + getSabadoCierre());
        if (domingo != null) {
            partes.add("Dom " + getDomingoApertura() + "–" + getDomingoCierre());
        } else {
            partes.add("Dom cerrado");
        }
        return String.join(" · ", partes);
    }

    private static Horario h(int horaApertura, int minutoApertura,
                             int horaCierre, int minutoCierre) {
        return new Horario(LocalTime.of(horaApertura, minutoApertura),
                LocalTime.of(horaCierre, minutoCierre));
    }

    public record Horario(LocalTime apertura, LocalTime cierre) {
    }
}
