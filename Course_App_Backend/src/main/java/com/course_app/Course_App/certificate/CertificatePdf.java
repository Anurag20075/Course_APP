package com.course_app.Course_App.certificate;

import com.course_app.Course_App.certificate.CertificateDto.Issued;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary;
import org.springframework.stereotype.Component;

import static org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName.*;

@Component
public class CertificatePdf {
    private static final Color NAVY = new Color(0x112E43);
    private static final Color GOLD = new Color(0x99672D);
    private static final Color TEAL = new Color(0x006662);
    private static final Color PAPER = new Color(0xFFFCF4);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH);

    public byte[] render(Issued data) throws IOException {
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            var page = new PDPage(new PDRectangle(842, 595));
            doc.addPage(page);
            doc.getDocumentInformation().setTitle("Course App | Certificate of Completion");
            var sans = new PDType1Font(HELVETICA);
            var bold = new PDType1Font(HELVETICA_BOLD);
            var serif = new PDType1Font(TIMES_ROMAN);
            try (var c = new PDPageContentStream(doc, page)) {
                rect(c, NAVY, 0, 0, 842, 595);
                rect(c, PAPER, 14, 14, 814, 567);
                c.setStrokingColor(GOLD);
                c.setLineWidth(0.8f);
                c.addRect(24, 24, 794, 547);
                c.stroke();
                for (int x : new int[]{24, 793}) {
                    for (int y : new int[]{24, 546}) {
                        rect(c, GOLD, x, y, 25, 25);
                        rect(c, PAPER, x + 3, y + 3, 19, 19);
                    }
                }
                center(c, bold, TEAL, 13, 518, "C O U R S E   A P P");
                center(c, serif, NAVY, 44, 455, "Certificate of Completion");
                rect(c, GOLD, 380, 433, 82, 1.5f);
                center(c, sans, NAVY, 13, 403, "This certifies that");
                field(doc, c, data.recipient(), 349, 42, TEAL, true);
                center(c, sans, NAVY, 13, 292, "has successfully completed the course");
                field(doc, c, data.courseTitle(), 237, 32, NAVY, false);
                rect(c, GOLD, 75, 175, 692, 0.7f);
                text(c, bold, GOLD, 10, 76, 144, "COMPLETED");
                text(c, serif, NAVY, 18, 76, 119, DATE.format(data.completedAt()));
                text(c, bold, GOLD, 10, 342, 144, "ISSUED");
                text(c, serif, NAVY, 18, 342, 119, DATE.format(data.issuedAt()));
                text(c, bold, TEAL, 10, 76, 86, "VERIFY ONLINE");
                text(c, sans, NAVY, 11, 76, 66, data.verificationCode());
                text(c, sans, NAVY, 10, 450, 66, "Scan the QR code or click to verify");
                qr(c, data.verificationUrl());
            }
            var link = new PDAnnotationLink();
            link.setRectangle(new PDRectangle(445, 54, 330, 110));
            var border = new PDBorderStyleDictionary();
            border.setWidth(0);
            link.setBorderStyle(border);
            var action = new PDActionURI();
            action.setURI(data.verificationUrl());
            link.setAction(action);
            page.getAnnotations().add(link);
            doc.save(bytes);
            return bytes.toByteArray();
        }
    }

    private void qr(PDPageContentStream c, String url) throws IOException {
        try {
            var matrix = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 1, 1,
                    Map.of(EncodeHintType.MARGIN, 4));
            float unit = 106f / matrix.getWidth();
            rect(c, Color.WHITE, 660, 55, 106, 106);
            c.setNonStrokingColor(NAVY);
            for (int y = 0; y < matrix.getHeight(); y++) {
                for (int x = 0; x < matrix.getWidth(); x++) {
                    if (matrix.get(x, y)) {
                        c.addRect(660 + x * unit, 55 + (matrix.getHeight() - y - 1) * unit, unit, unit);
                    }
                }
            }
            c.fill();
        } catch (com.google.zxing.WriterException e) {
            throw new IOException("Could not encode verification link", e);
        }
    }

    // Java logical fonts allow host font fallback for names outside PDF's standard Latin fonts.
    private void field(PDDocument doc, PDPageContentStream c, String value, int midY,
                       int preferred, Color color, boolean serif) throws IOException {
        String label = value.replaceAll("[\\p{Cc}\\p{Zl}\\p{Zp}]", " ").strip();
        var font = new PDType1Font(serif ? TIMES_BOLD : HELVETICA_BOLD);
        try {
            float width = font.getStringWidth(label) / 1000f;
            float size = Math.min(preferred, 690 / Math.max(width, 1));
            if (size >= 17) {
                center(c, font, color, size, midY - size * 0.32f, label);
                return;
            }
        } catch (IllegalArgumentException unsupportedGlyph) {
            // Render the complete string using the host's available fonts below.
        }
        var image = new BufferedImage(2800, 320, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(PAPER);
            graphics.fillRect(0, 0, 2800, 320);
            graphics.setColor(color);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            for (int size = preferred * 4; size >= 20; size--) {
                var f = new Font(serif ? Font.SERIF : Font.SANS_SERIF, Font.BOLD, size);
                var metrics = graphics.getFontMetrics(f);
                var lines = new java.util.ArrayList<String>();
                for (int start = 0; start < label.length();) {
                    int end = start;
                    while (end < label.length()) {
                        int next = label.offsetByCodePoints(end, 1);
                        if (metrics.stringWidth(label.substring(start, next)) > 2760) break;
                        end = next;
                    }
                    if (end < label.length() && label.lastIndexOf(' ', end) > start) {
                        end = label.lastIndexOf(' ', end);
                    }
                    lines.add(label.substring(start, end).strip());
                    start = end;
                }
                int height = lines.size() * metrics.getHeight();
                if (height > 316) continue;
                graphics.setFont(f);
                int y = (320 - height) / 2 + metrics.getAscent();
                for (String line : lines) {
                    graphics.drawString(line, (2800 - metrics.stringWidth(line)) / 2, y);
                    y += metrics.getHeight();
                }
                break;
            }
        } finally {
            graphics.dispose();
        }
        c.drawImage(LosslessFactory.createFromImage(doc, image), 71, midY - 40, 700, 80);
    }

    private void center(PDPageContentStream c, PDFont font, Color color, float size,
                        float y, String value) throws IOException {
        text(c, font, color, size, 421 - font.getStringWidth(value) * size / 2000, y, value);
    }

    private void text(PDPageContentStream c, PDFont font, Color color, float size,
                      float x, float y, String value) throws IOException {
        c.beginText();
        c.setFont(font, size);
        c.setNonStrokingColor(color);
        c.newLineAtOffset(x, y);
        c.showText(value);
        c.endText();
    }

    private void rect(PDPageContentStream c, Color color, float x, float y, float w, float h) throws IOException {
        c.setNonStrokingColor(color);
        c.addRect(x, y, w, h);
        c.fill();
    }
}
