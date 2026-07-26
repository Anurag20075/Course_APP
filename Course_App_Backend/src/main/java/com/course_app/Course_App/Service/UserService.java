package com.course_app.Course_App.Service;

import com.course_app.Course_App.DTO.RegisterReq;
import com.course_app.Course_App.Entity.UserEntity;

public interface UserService {
    UserEntity registerUser(RegisterReq request);
}
