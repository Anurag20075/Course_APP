package com.course_app.Course_App.certificate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.EnrollmentRepository;
import com.course_app.Course_App.Repo.UserRepository;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.time.LocalDateTime;
import java.util.Optional;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class CertificateTests {
    private final UserEntity user = new UserEntity();
    private final CourseEntity course = new CourseEntity();
    private final EnrollmentEntity enrollment = new EnrollmentEntity(user, course);
    private final CertificateRepository certificates = mock(CertificateRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final CertificateService service = new CertificateService(certificates, enrollments, users,
            "https://learn.example.org/");

    private Certificate certificate() {
        user.setId(3L);
        user.setUsername("Aarav Sharma");
        user.setRole(Role.STUDENT);
        course.setId(7L);
        course.setTitle("Java and Spring Boot");
        enrollment.complete(LocalDateTime.of(2026, 12, 1, 10, 30));
        when(users.findByEmail("student")).thenReturn(Optional.of(user));
        when(enrollments.findForUpdateByStudentIdAndCourseId(3L, 7L)).thenReturn(Optional.of(enrollment));
        when(enrollments.findByStudentIdAndCourseId(3L, 7L)).thenReturn(Optional.of(enrollment));
        var cert = new Certificate(enrollment);
        when(certificates.findByEnrollmentId(enrollment.getId())).thenReturn(Optional.of(cert));
        when(certificates.findByVerificationCode(cert.getVerificationCode())).thenReturn(Optional.of(cert));
        return cert;
    }

    @Test
    void reissueKeepsOriginalSnapshot() {
        var cert = certificate();
        course.setTitle("New title");
        user.setUsername("renamed");
        var result = service.issue(7L, () -> "student");
        assertEquals("Aarav Sharma", result.recipient());
        assertEquals("Java and Spring Boot", result.courseTitle());
        assertEquals(cert.getVerificationCode(), result.verificationCode());
        verify(certificates, never()).saveAndFlush(any());
    }

    @Test
    void revocationIsPermanentAndIdempotent() {
        var cert = certificate();
        var admin = new UserEntity();
        admin.setRole(Role.ADMIN);
        when(users.findByEmail("admin")).thenReturn(Optional.of(admin));
        String code = cert.getVerificationCode();
        when(certificates.findForUpdateByVerificationCode(code)).thenReturn(Optional.of(cert));
        service.revoke(code, () -> "admin");
        var time = cert.getRevokedAt();
        assertNotNull(time);
        service.revoke(code, () -> "admin");
        assertEquals(time, cert.getRevokedAt());
        assertEquals(CertificateDto.Status.REVOKED, service.verify(code).status());
        assertNull(service.verify(code).recipient());
        assertEquals(410, assertThrows(ResponseStatusException.class,
                () -> service.issue(7L, () -> "student")).getStatusCode().value());
        assertEquals(410, assertThrows(ResponseStatusException.class,
                () -> service.forDownload(7L, () -> "student")).getStatusCode().value());
    }

    @Test
    void pdfIsOnePageWithScannableVerificationCode() throws Exception {
        certificate();
        var data = service.forDownload(7L, () -> "student");
        try (var pdf = Loader.loadPDF(new CertificatePdf().render(data))) {
            assertEquals(1, pdf.getNumberOfPages());
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains(data.verificationCode()));
            assertTrue(text.contains(data.recipient()));
            var image = new PDFRenderer(pdf).renderImageWithDPI(0, 144);
            int w = image.getWidth(), h = image.getHeight();
            var pixels = new RGBLuminanceSource(w, h, image.getRGB(0, 0, w, h, null, 0, w));
            var decoded = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(pixels)));
            assertEquals(data.verificationUrl(), decoded.getText());
        }
    }

    @Test
    void longUnicodeValuesFitOnOnePage() throws Exception {
        certificate();
        var data = service.forDownload(7L, () -> "student");
        var longFields = new CertificateDto.Issued(7L, data.verificationCode(), data.verificationUrl(),
                data.status(), "W".repeat(255), "Δοκιμή ".repeat(36), data.completedAt(), data.issuedAt());
        try (var pdf = Loader.loadPDF(new CertificatePdf().render(longFields))) {
            assertEquals(1, pdf.getNumberOfPages());
        }
    }
}
