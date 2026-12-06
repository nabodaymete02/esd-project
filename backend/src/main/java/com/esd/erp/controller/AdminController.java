package com.esd.erp.controller;

import com.esd.erp.dto.StudentDto;
import com.esd.erp.service.CourseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final CourseService courseService;

    public AdminController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping("/courses/{id}/students")
    public List<StudentDto> enrolledStudents(@PathVariable Long id) {
        return courseService.getEnrolledStudents(id);
    }
}
