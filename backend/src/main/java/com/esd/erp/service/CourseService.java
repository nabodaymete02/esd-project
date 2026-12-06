package com.esd.erp.service;

import com.esd.erp.dto.CourseDto;
import com.esd.erp.dto.PrerequisiteDto;
import com.esd.erp.dto.StudentDto;
import com.esd.erp.entity.Course;
import com.esd.erp.entity.Student;
import com.esd.erp.exception.ApiException;
import com.esd.erp.repository.CourseRepository;
import com.esd.erp.repository.StudentCourseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final StudentCourseRepository studentCourseRepository;

    public CourseService(CourseRepository courseRepository, StudentCourseRepository studentCourseRepository) {
        this.courseRepository = courseRepository;
        this.studentCourseRepository = studentCourseRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseDto> getAllCourses() {
        Map<Long, Long> enrolled = new HashMap<>();
        for (Object[] row : studentCourseRepository.countPerCourse()) {
            enrolled.put((Long) row[0], (Long) row[1]);
        }
        return courseRepository.findAllByOrderByCodeAsc().stream()
                .map(c -> toDto(c, enrolled.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentDto> getEnrolledStudents(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Course not found");
        }
        return studentCourseRepository.findByCourseIdOrderByStudentRollNumberAsc(courseId).stream()
                .map(sc -> {
                    Student s = sc.getStudent();
                    return new StudentDto(s.getId(), s.getRollNumber(), s.getFullName(), s.getEmail());
                })
                .toList();
    }

    private CourseDto toDto(Course c, long enrolled) {
        List<PrerequisiteDto> prereqs = c.getPrerequisites().stream()
                .map(p -> new PrerequisiteDto(p.getPrerequisite().getId(), p.getPrerequisite().getCode(), p.getPrerequisite().getName()))
                .toList();
        String faculty = c.getFaculty() == null ? "TBA" : c.getFaculty().getFullName();
        return new CourseDto(c.getId(), c.getCode(), c.getName(), c.getDescription(), c.getYear(), c.getTerm(),
                faculty, c.getCredits(), c.getCapacity(), enrolled, prereqs);
    }
}
