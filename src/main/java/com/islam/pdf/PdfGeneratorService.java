package com.islam.pdf;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

@Service
public class PdfGeneratorService {

    private final TemplateEngine templateEngine;

    public PdfGeneratorService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    public byte[] generatePdf(String templateName, Map<String, Object> data) {
        Context context = new Context();
        context.setVariables(data);
        context.setVariable("date", LocalDate.now().toString());

        String htmlContent = templateEngine.process(templateName, context);

        try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(htmlContent);
            renderer.layout();
            renderer.createPDF(os);
            return os.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating PDF", e);
        }
    }

    public void generatePdfFromHtmlTemplate(OutputStream outputStream, String templateName, Context context, String watermarkText) {
        try {
            String htmlContent = templateEngine.process(templateName, context);

            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(htmlContent);
            renderer.layout();
            renderer.createPDF(byteArrayOutputStream);
            byteArrayOutputStream.close();

            byte[] pdfBytes = byteArrayOutputStream.toByteArray();

            if (watermarkText != null && !watermarkText.trim().isEmpty()) {
                addWatermark(pdfBytes, outputStream, watermarkText);
            } else {
                outputStream.write(pdfBytes);
            }

        } catch (DocumentException | IOException e) {
            throw new RuntimeException("Error during PDF generation: " + e.getMessage(), e);
        }
    }

    private void addWatermark(byte[] pdfBytes, OutputStream outputStream, String watermarkText) throws IOException, DocumentException {
        // Split the watermark text into lines
        String[] watermarkLines = watermarkText.split("\\|");

        PdfReader reader = new PdfReader(pdfBytes);
        PdfStamper stamper = new PdfStamper(reader, outputStream);

        // Define font and state for the watermark
        BaseFont baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.EMBEDDED);
        PdfGState graphicsState = new PdfGState();
        graphicsState.setFillOpacity(0.15f); // Watermark opacity

        int totalPages = reader.getNumberOfPages();
        for (int i = 1; i <= totalPages; i++) {
            PdfContentByte contentByte = stamper.getOverContent(i);
            Rectangle pageSize = reader.getPageSizeWithRotation(i);

            contentByte.saveState();
            contentByte.setGState(graphicsState);
            contentByte.setFontAndSize(baseFont, 15);
            contentByte.beginText();

            // Adjust spacing to prevent overlap while ensuring coverage
            float verticalSpacing = 120;
            float horizontalSpacing = 250;

            // Calculate extra margin needed for 45-degree rotation
            // At 45 degrees, the text extends diagonally
            float extraMargin = 200; // Buffer to cover edges

            float startY = -extraMargin;
            float endY = pageSize.getHeight() + extraMargin;
            float startX = -extraMargin;
            float endX = pageSize.getWidth() + extraMargin;

            // Create a tiled pattern of the watermark
            for (float y = startY; y < endY; y += verticalSpacing) {
                for (float x = startX; x < endX; x += horizontalSpacing) {
                    // Add each line of the watermark with a vertical offset
                    float yOffset = 0;
                    for (String line : watermarkLines) {
                        contentByte.showTextAligned(Element.ALIGN_CENTER, line.trim(), x, y - yOffset, 45);
                        yOffset += 20; // Space between lines
                    }
                }
            }
            contentByte.endText();
            contentByte.restoreState();
        }

        stamper.close();
        reader.close();
    }

    private String generateQrCodeAsBase64(String text) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, 100, 100);

            ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
            byte[] pngData = pngOutputStream.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(pngData);

        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public void generateVisitRequestPdf(OutputStream outputStream) {
        Context context = new Context();
        String requestId = "EPT8007248";
        String visitDateFrom = "2025-10-01";
        String visitDateTo = "2025-10-20";
        String entryLocation = "RDC103";

        context.setVariable("generationDate", new SimpleDateFormat("dd-MM-yy").format(new Date()));
        context.setVariable("requestId", requestId);
        context.setVariable("requestUrl", "https://selfservices.stc.com.sa/group/i-gate/shared-services/inbox?id=" + requestId);
        context.setVariable("requesterName", "Mohammed Sayeed Uddin Khan");
        context.setVariable("requesterMobile", "966555555555");
        context.setVariable("siteType", "DC");
        context.setVariable("district", "RIYADH");
        context.setVariable("entryLocation", entryLocation);
        context.setVariable("visitDateFrom", visitDateFrom);
        context.setVariable("visitDateTo", visitDateTo);
        context.setVariable("reasonForVisit", "Site Survey");
        context.setVariable("escortName", "Mohammed Sayeed Uddin Khan");
        context.setVariable("escortEmail", "saymkhan@center3.com");

        List<Visitor> visitors = new ArrayList<>();
        visitors.add(new Visitor("Ahsan Ali Siddiqui", "+966555555555", "2222222222", generateQrCodeAsBase64("Visitor: Ahsan Ali Siddiqui, ID: 2605033766")));
        visitors.add(new Visitor("Muhammad Imtiaz", "+966555555555", "2222222222", generateQrCodeAsBase64("Visitor: Muhammad Imtiaz, ID: FP1163304")));
        visitors.add(new Visitor("Ayman Abed Saleh Qashta", "+966555555555", "2222222222", generateQrCodeAsBase64("Visitor: Ayman Abed Saleh Qashta, ID: 2602950285")));
        visitors.add(new Visitor("Mohammed Omar Khaled Mawad", "+966555555555", "2222222222", generateQrCodeAsBase64("Visitor: Mohammed Omar Khaled Mawad, ID: 2162089532")));
        context.setVariable("visitors", visitors);

        // --- Construct watermark text and generate PDF ---
        String watermarkText = String.format("%s - %s - %s - %s", requestId, visitDateFrom, visitDateTo, entryLocation);

        generatePdfFromHtmlTemplate(outputStream, "ept_template", context, watermarkText);
    }

}
