package com.utp.library.service;

import com.utp.library.model.Solicitud;
import com.utp.library.model.Usuario;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.util.Matrix;
import org.springframework.stereotype.Service;

/**
 * Genera el comprobante (boleta) en PDF de una reserva de préstamo,
 * con los datos de contacto del solicitante, el libro, la sede y el
 * horario de recogida elegido. Incluye el logotipo de la UTP en la parte
 * superior y se organiza de forma profesional y limpia.
 */
@Service
public class ComprobanteService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final float MARGEN = 50f;

    public byte[] generar(Solicitud solicitud) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             PDDocument document = new PDDocument()) {

            PDPage page = new PDPage();
            document.addPage(page);
            PDPageContentStream content = new PDPageContentStream(document, page);
            float y = page.getMediaBox().getHeight();

            // Encabezado con logotipo de la Universidad Tecnológica del Perú.
            byte[] logoBytes = leerLogo();
            if (logoBytes != null && logoBytes.length > 0) {
                try {
                    File tempFile = File.createTempFile("utp-logo-", ".png");
                    FileOutputStream fos = new FileOutputStream(tempFile);
                    fos.write(logoBytes);
                    fos.close();
                    try {
                        PDImageXObject logo = PDImageXObject.createFromFile(tempFile.getAbsolutePath(), document);
                        float escala = 56f / logo.getWidth();
                        float alto = logo.getHeight() * escala;
                        content.drawImage(logo, new Matrix(escala, 0, 0, escala, MARGEN, y - alto));
                    } finally {
                        tempFile.delete();
                    }
                } catch (IOException ex) {
                    // Si no se puede incrustar el logotipo se emite el comprobante sin él.
                }
            }
            y -= 72;

            content.beginText();
            content.setFont(PDType1Font.HELVETICA_BOLD, 16);
            content.newLineAtOffset(MARGEN, y);
            content.showText("UTP Library - Comprobante de Reserva");
            content.endText();
            y -= 24;

            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 11);
            content.newLineAtOffset(MARGEN, y);
            content.showText("Solicitud: " + valor(solicitud.getCodigo()));
            content.endText();
            y -= 16;

            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 11);
            content.newLineAtOffset(MARGEN, y);
            content.showText("Fecha de reserva: " + solicitud.getFechaSolicitud().format(FORMATO_FECHA_HORA));
            content.endText();
            y -= 16;

            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 11);
            content.newLineAtOffset(MARGEN, y);
            content.showText("Estado: " + solicitud.getEstado());
            content.endText();
            y -= 34;

            // Datos del solicitante.
            y = seccion(content, y, "DATOS DEL SOLICITANTE");
            y = linea(content, y, "Nombre", solicitud.getUsuario().getNombre());
            y = linea(content, y, "Codigo", solicitud.getUsuario().getCodigo());
            y = linea(content, y, "Correo", solicitud.getUsuario().getCorreo());
            y = linea(content, y, "Telefono", solicitud.getTelefono());
            y -= 18;

            // Datos del libro.
            y = seccion(content, y, "DATOS DEL LIBRO");
            y = linea(content, y, "Libro", solicitud.getEjemplar().getLibro().getTitulo());
            y = linea(content, y, "Autor", solicitud.getEjemplar().getLibro().getAutor());
            y = linea(content, y, "ISBN", solicitud.getEjemplar().getLibro().getIsbn());
            y = linea(content, y, "Anio", String.valueOf(solicitud.getEjemplar().getLibro().getAnio()));
            y -= 18;

            // Reserva de recogida.
            y = seccion(content, y, "RESERVA DE RECOGIDA");
            y = linea(content, y, "Sede", solicitud.getSede() != null ? solicitud.getSede().getNombre() : "");
            y = linea(content, y, "Fecha de recogida",
                    solicitud.getFechaRecogida() != null ? solicitud.getFechaRecogida().format(FORMATO_FECHA_HORA) : "Por confirmar");
            y = linea(content, y, "Devolucion estimada",
                    solicitud.getFechaDevolucionEstimada() != null ? solicitud.getFechaDevolucionEstimada().format(FORMATO_FECHA) : "Por confirmar");
            y -= 18;

            // Nota final.
            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 9);
            content.newLineAtOffset(MARGEN, y);
            content.showText("Comprobante de la reserva emitido por UTP Library. El plazo de prestamo");
            content.endText();
            y -= 12;
            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 9);
            content.newLineAtOffset(MARGEN, y);
            content.showText("aplica segun el rol del solicitante: estudiante 14 dias o docente 21 dias. Conserve");
            content.endText();
            y -= 12;
            content.beginText();
            content.setFont(PDType1Font.HELVETICA, 9);
            content.newLineAtOffset(MARGEN, y);
            content.showText("este comprobante como constancia de la reserva realizada.");
            content.endText();

            content.close();
            document.save(out);
            return out.toByteArray();
    } catch (Exception ex) {
        throw new IllegalStateException("No se pudo generar el comprobante de reserva.", ex);
    }
}

private float seccion(PDPageContentStream content, float y, String titulo) throws IOException {
    content.beginText();
    content.setFont(PDType1Font.HELVETICA_BOLD, 12);
    content.newLineAtOffset(MARGEN, y);
    content.showText(titulo);
    content.endText();
    return y - 20;
}

private float linea(PDPageContentStream content, float y, String campo, String valor) throws IOException {
    content.beginText();
    content.setFont(PDType1Font.HELVETICA, 10);
    content.newLineAtOffset(MARGEN, y);
    content.showText(campo + ": " + valor);
    content.endText();
    return y - 14;
}

private byte[] leerLogo() {
    try (InputStream in = getClass().getResourceAsStream("/static/img/utp-logo.png")) {
        if (in == null) {
            return null;
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int leidos;
        while ((leidos = in.read(buffer)) > 0) {
            bos.write(buffer, 0, leidos);
        }
        return bos.toByteArray();
    } catch (IOException ex) {
        return null;
    }
}

private String valor(String valor) {
    return valor == null ? "" : valor;
}
}
