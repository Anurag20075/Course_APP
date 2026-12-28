package com.course_app.Course_App.certificate;

import com.course_app.Course_App.certificate.CertificateDto.*;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class CertificateController {
    private final CertificateService service;
    private final CertificatePdf pdf;

    @PutMapping("/my-learning/{courseId}/certificate")
    public Issued issue(@PathVariable Long courseId, Principal principal) {
        return service.issue(courseId, principal);
    }

    @GetMapping("/my-learning/certificates")
    public List<Issued> list(Principal principal) {
        return service.list(principal);
    }

    @GetMapping("/my-learning/{courseId}/certificate/pdf")
    public ResponseEntity<byte[]> download(@PathVariable Long courseId, Principal principal) throws IOException {
        var certificate = service.forDownload(courseId, principal);
        var disposition = ContentDisposition.attachment()
                .filename("certificate-" + certificate.verificationCode() + ".pdf").build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString()).body(pdf.render(certificate));
    }

    @GetMapping("/certificates/verify/{code}")
    public ResponseEntity<Verification> verify(@PathVariable String code) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.verify(code));
    }

    @PutMapping("/admin/certificates/{code}/revoke")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable String code, Principal principal) {
        service.revoke(code, principal);
    }
}
