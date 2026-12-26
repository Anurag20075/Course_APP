package com.course_app.Course_App.Config;

import java.io.IOException;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import com.course_app.Course_App.payload.ErrorResponse;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class SecurityErrors {
    private final ObjectMapper mapper;

    public SecurityErrors(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public void write(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        mapper.writeValue(response.getOutputStream(), new ErrorResponse(LocalDateTime.now(), status, message));
    }
}
