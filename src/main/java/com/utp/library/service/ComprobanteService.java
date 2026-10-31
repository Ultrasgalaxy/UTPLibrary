package com.utp.library.service;

import com.utp.library.model.Solicitud;
import com.utp.library.model.Usuario;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

/**
 * Genera el comprobante (boleta) en PDF de una reserva de préstamo,
 * con los datos de contacto del solicitante, el libro, la sede y el
 * horario de recogida elegido.
 */
@Service
public class ComprobanteService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public byte[] generar(Solicitud solicitud) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             PDDocument document = new PDDocument()) {

            PDPage page = new PDPage();
            document.addPage(page);
            PDPageContentStream content = new PDPageContentStream(document, page);
            float margen = 50;
            float y = page.getMediaBox().getHeight();

            content.beginText();
            content.setFont(PDType1Font.HELVETICA_BOLD, 16);
            content.newLineAtOffset(margen, y - 20);
            content.showText("UTP Library - Comprobante de Reserva");
            content.endText();

            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 11);
            content.newLineAtOffset(margen, y - 38);
            content.showText("Solicitud: " + solicitud.getCodigo());
            content.endText();

            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 11);
            content.newLineAtOffset(margen, y - 52);
            content.showText("Fecha de reserva: "
                    + solicitud.getFechaSolicitud().format(FORMATO_FECHA_HORA));
            content.endText();

            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 11);
            content.newLineAtOffset(margen, y - 66);
            content.showText("Estado: " + solicitud.getEstado());
            content.endText();

            y -= 95;
            content.setFont(PDType1Font.HELVETICA_BOLD, 12);
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("DATOS DEL SOLICITANTE");
            content.endText();
            y -= 16;
            content.setFont(PDType1Font.HELVETICA, 10);
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Nombre: " + valor(solicitud.getUsuario().getNombre()));
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Codigo: " + solicitud.getUsuario().getCodigo());
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Correo: " + solicitud.getUsuario().getCorreo());
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Telefono: " + valor(solicitud.getTelefono()));
            content.endText();
            y -= 22;

            content.setFont(PDType1Font.HELVETICA_BOLD, 12);
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("DATOS DEL LIBRO");
            content.endText();
            y -= 16;
            content.setFont(PDType1Font.HELVETICA, 10);
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Libro: " + valor(solicitud.getEjemplar().getLibro().getTitulo()));
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Autor: " + valor(solicitud.getEjemplar().getLibro().getAutor()));
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("ISBN: " + valor(solicitud.getEjemplar().getLibro().getIsbn()));
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Anio: " + solicitud.getEjemplar().getLibro().getAnio());
            content.endText();
            y -= 22;

            content.setFont(PDType1Font.HELVETICA_BOLD, 12);
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("RESERVA DE RECOGIDA");
            content.endText();
            y -= 16;
            content.setFont(PDType1Font.HELVETICA, 10);
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Sede: " + valor(solicitud.getSede() != null ? solicitud.getSede().getNombre() : null));
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Fecha de recogida: "
                    + (solicitud.getFechaRecogida() != null ? solicitud.getFechaRecogida().format(FORMATO_FECHA_HORA) : "Por confirmar"));
            content.endText();
            y -= 13;
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Devolucion estimada: "
                    + (solicitud.getFechaDevolucionEstimada() != null ? solicitud.getFechaDevolucionEstimada().format(FORMATO_FECHA) : "Por confirmar"));
            content.endText();
            y -= 20;

            content.setFont(PDType1Font.HELVETICA, 9);
            content.beginText();
            content.newLineAtOffset(margen, y);
            content.showText("Comprobante de la reserva emitido por UTP Library. El plazo de");
            content.endText();
            content.beginText();
            content.newLineAtOffset(margen, y - 12);
            content.showText("prestamo aplica segun el rol del solicitante: estudiante 14 dias o");
            content.endText();
            content.beginText();
            content.newLineAtOffset(margen, y - 24);
            content.showText("docente 21 dias. Conserve este comprobante como constancia de la");
            content.endText();
            content.beginText();
            content.newLineAtOffset(margen, y - 36);
            content.showText("reserva realizada.");
            content.endText();

            content.close();
            document.save(out);
            return out.toByteArray();
    } catch (Exception ex) {
        throw new IllegalStateException("No se pudo generar el comprobante de reserva.", ex);
    }
}

    private String valor(String valor) {
        return valor == null ? "" : valor;
    }
}
