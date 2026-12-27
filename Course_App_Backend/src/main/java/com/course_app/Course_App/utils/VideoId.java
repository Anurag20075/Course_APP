package com.course_app.Course_App.utils;

import java.util.regex.Pattern;
import com.course_app.Course_App.exception.InvalidCourseRequestException;

public final class VideoId {
    private VideoId() {}

    public static String parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String url = value.trim();
        if (url.matches("[A-Za-z0-9_-]{11}")) {
            return url;
        }
        String regex = "^(?:https?:\\/\\/)?(?:www\\.)?(?:m\\.)?(?:youtu\\.be\\/|youtube\\.com\\/(?:embed\\/|v\\/|watch\\?v=|watch\\?.+&v=))([\\w-]{11})(?:[\\?\\&].*)?$";
        var matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(url);
        if (!matcher.matches()) {
            throw new InvalidCourseRequestException();
        }
        return matcher.group(1);
    }
}
