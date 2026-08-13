// package com.course_app.Course_App.Service.ServiceImpl;

// import java.util.List;

// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.stereotype.Service;
// import com.course_app.Course_App.Entity.CourseEntity;
// import com.course_app.Course_App.Repo.CourseRepo;
// import com.course_app.Course_App.Service.CourseService;
// import com.course_app.Course_App.exception.CourseNotFoundException;
// import com.course_app.Course_App.exception.DuplicateResourceException;

// @Service
// public class CourseServiceImpl implements CourseService {

//     @Autowired
//     private CourseRepo courseRepo;

//     @Override
//     public List<CourseEntity> getCourses() {
//         return courseRepo.findAll();
//     }

//     @Override
//     public CourseEntity addCourse(CourseEntity course) {
//         if (courseRepo.existsByTitle(course.getTitle())) {
//             throw new DuplicateResourceException(course.getTitle());
//         }

//         return courseRepo.save(course);
//     }

//     @Override
//     public void deleteCourse(Long id) {
//         CourseEntity course = courseRepo.findById(id)
//                 .orElseThrow(() -> new CourseNotFoundException(id));
//         courseRepo.delete(course);
//     }

//     @Override
//     public CourseEntity getCourse(Long id) {
//         CourseEntity course = courseRepo.findById(id)
//                 .orElseThrow(() -> new CourseNotFoundException(id));
//         return course;
//     }

//     @Override
//     public CourseEntity updateCourse(Long id, CourseEntity course) {

//         CourseEntity existingCourse = courseRepo.findById(id)
//                 .orElseThrow(() -> new CourseNotFoundException(id));

//         if (course.getTitle() != null && !course.getTitle().isBlank()) {

//             if (courseRepo.existsByTitle(course.getTitle()) &&
//                     !existingCourse.getTitle().equals(course.getTitle())) {

//                 throw new DuplicateResourceException(
//                         "Course already exists with title: " + course.getTitle());
//             }

//             existingCourse.setTitle(course.getTitle());
//         }

//         if (course.getDescription() != null && !course.getDescription().isBlank()) {
//             existingCourse.setDescription(course.getDescription());
//         }
//         if (course.getInstructor() != null && !course.getInstructor().isBlank()) {
//             existingCourse.setInstructor(course.getInstructor());
//         }

//         return courseRepo.save(existingCourse);
//     }

//     @Override
//     public List<CourseEntity> searchCourses(String keyword) {
//         if (keyword == null || keyword.trim().isEmpty()) {
//             return courseRepo.findAll();
//         }
//         return courseRepo.searchCoursesbykeyword(keyword);
//     }

// }

package com.course_app.Course_App.Service.ServiceImpl;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.course_app.Course_App.Entity.CourseEntity;
import com.course_app.Course_App.Repo.CourseRepo;
import com.course_app.Course_App.Service.CourseService;
import com.course_app.Course_App.exception.CourseNotFoundException;
import com.course_app.Course_App.exception.DuplicateResourceException;

@Service
public class CourseServiceImpl implements CourseService {

    @Autowired
    private CourseRepo courseRepo;

    @Override
    public List<CourseEntity> getCourses() {
        return courseRepo.findAll();
    }

    @Override
    public CourseEntity addCourse(CourseEntity course) {
        if (courseRepo.existsByTitle(course.getTitle())) {
            throw new DuplicateResourceException(course.getTitle());
        }

        // Extract and replace videoUrl with just the extracted 11-character Video ID
        String youtubeId = extractYouTubeId(course.getVideoUrl());
        course.setVideoUrl(youtubeId);

        return courseRepo.save(course);
    }

    @Override
    public void deleteCourse(Long id) {
        CourseEntity course = courseRepo.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));
        courseRepo.delete(course);
    }

    @Override
    public CourseEntity getCourse(Long id) {
        return courseRepo.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));
    }

    @Override
    public CourseEntity updateCourse(Long id, CourseEntity course) {

        CourseEntity existingCourse = courseRepo.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));

        if (course.getTitle() != null && !course.getTitle().isBlank()) {
            if (courseRepo.existsByTitle(course.getTitle()) &&
                    !existingCourse.getTitle().equals(course.getTitle())) {
                throw new DuplicateResourceException(
                        "Course already exists with title: " + course.getTitle());
            }
            existingCourse.setTitle(course.getTitle());
        }

        if (course.getDescription() != null && !course.getDescription().isBlank()) {
            existingCourse.setDescription(course.getDescription());
        }

        if (course.getInstructor() != null && !course.getInstructor().isBlank()) {
            existingCourse.setInstructor(course.getInstructor());
        }

        // If a new videoUrl is provided during update, extract and update the ID
        if (course.getVideoUrl() != null && !course.getVideoUrl().isBlank()) {
            String youtubeId = extractYouTubeId(course.getVideoUrl());
            existingCourse.setVideoUrl(youtubeId);
        }

        return courseRepo.save(existingCourse);
    }

    @Override
    public List<CourseEntity> searchCourses(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return courseRepo.findAll();
        }
        return courseRepo.searchCoursesbykeyword(keyword);
    }

    // Helper method to extract YouTube ID
    private String extractYouTubeId(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("Video URL cannot be empty");
        }

        String regex = "^(?:https?:\\/\\/)?(?:www\\.)?(?:m\\.)?(?:youtu\\.be\\/|youtube\\.com\\/(?:embed\\/|v\\/|watch\\?v=|watch\\?.+&v=))([\\w-]{11})(?:[\\?\\&].*)?$";
        Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(url.trim());

        if (matcher.find()) {
            return matcher.group(1);
        }

        throw new IllegalArgumentException("Invalid YouTube URL: " + url);
    }

}
