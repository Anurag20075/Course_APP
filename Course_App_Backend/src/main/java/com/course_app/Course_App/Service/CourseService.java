package com.course_app.Course_App.Service;

import java.security.Principal;
import java.util.List;
import com.course_app.Course_App.DTO.*;

public interface CourseService {
    List<CourseResponse> getCourses();
    CourseResponse getCourse(Long id);
    List<CourseResponse> searchCourses(String query);
    CourseResponse addCourse(CreateCourseRequest request, Principal principal);
    CourseResponse updateCourse(Long id, UpdateCourseRequest request, Principal principal);
    void deleteCourse(Long id, Principal principal);
}
