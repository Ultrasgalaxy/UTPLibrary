package com.utp.library.comprobante;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ComprobanteLogoTest {

    private static final float MARGEN = 50f;
    private static final float ANCHO_LOGO = 150f;
    private static final float ALTO_LOGO = 47f;
    private static final float TOPE_LOGO = 10f;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void comprobanteIncluyeElLogoVisibleDeLaUniversidad() throws Exception {
        MockHttpSession session = (MockHttpSession) mockMvc
                .perform(formLogin("/login").user("alumno12345").password("alumno123"))
                .andReturn()
                .getRequest()
                .getSession(false);

        byte[] pdf = mockMvc.perform(get("/solicitudes/S-1001/comprobante").session(session))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        try (PDDocument document = PDDocument.load(pdf)) {
            PDPage page = document.getPage(0);

            boolean hayImagen = false;
            for (COSName nombre : page.getResources().getXObjectNames()) {
                if (page.getResources().getXObject(nombre) instanceof PDImageXObject) {
                    hayImagen = true;
                }
            }
            assertTrue(hayImagen, "El PDF debe llevar embebido el logo de la universidad");

            String texto = new PDFTextStripper().getText(document);
            assertTrue(texto.contains("UTP Library - Comprobante de Reserva"),
                    "El PDF debe llevar el encabezado del comprobante");

            BufferedImage render = new PDFRenderer(document).renderImage(0);
            float escala = render.getWidth() / page.getMediaBox().getWidth();
            int x0 = Math.round(MARGEN * escala);
            int x1 = Math.round((MARGEN + ANCHO_LOGO) * escala);
            int y1 = Math.round((TOPE_LOGO + ALTO_LOGO + 4) * escala);
            int noBlancos = 0;
            for (int x = x0; x < x1; x++) {
                for (int y = 0; y < y1; y++) {
                    int rgb = render.getRGB(x, y);
                    int rojo = (rgb >>> 16) & 0xFF;
                    int verde = (rgb >>> 8) & 0xFF;
                    int azul = rgb & 0xFF;
                    if (rojo < 250 || verde < 250 || azul < 250) {
                        noBlancos++;
                    }
                }
            }
            int total = (x1 - x0) * y1;
            assertTrue(noBlancos > total / 10,
                    "El logo debe verse en la esquina superior izquierda del PDF, píxeles visibles: "
                            + noBlancos + "/" + total);
        }
    }
}
