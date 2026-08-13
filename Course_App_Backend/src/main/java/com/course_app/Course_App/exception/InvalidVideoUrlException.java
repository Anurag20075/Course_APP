package com.course_app.Course_App.exception;

public class InvalidVideoUrlException extends RuntimeException {
    public InvalidVideoUrlException(String videoUrl) {
        super("Invalid video URL: " + videoUrl);
    }
}
