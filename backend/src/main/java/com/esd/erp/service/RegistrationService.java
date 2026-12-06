package com.esd.erp.service;

import com.esd.erp.entity.Course;
import com.esd.erp.entity.CoursePrerequisite;
import com.esd.erp.entity.Student;
import com.esd.erp.entity.StudentCourse;
import com.esd.erp.exception.ApiException;
import com.esd.erp.repository.CourseRepository;
import com.esd.erp.repository.StudentCourseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RegistrationService {

    private static final int MIN_COURSES = 4;
    private static final int MAX_COURSES = 6;

    private final CourseRepository courseRepository;
    private final StudentCourseRepository studentCourseRepository;

    public RegistrationService(CourseRepository courseRepository, StudentCourseRepository studentCourseRepository) {
        this.courseRepository = courseRepository;
        this.studentCourseRepository = studentCourseRepository;
    }

    @Transactional(readOnly = true)
    public List<Long> getSelectedCourseIds(Student student) {
        return studentCourseRepository.findByStudentId(student.getId()).stream()
                .map(sc -> sc.getCourse().getId())
                .toList();
    }

    @Transactional
    public List<Long> saveSelection(Student student, List<Long> courseIds) {
        Set<Long> selected = new HashSet<>(courseIds);
        if (selected.size() != courseIds.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A course is selected more than once");
        }
        if (selected.size() < MIN_COURSES || selected.size() > MAX_COURSES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Select minimum 4 and maximum 6 courses");
        }

        List<Course> courses = courseRepository.findAllByIdForUpdate(selected);
        if (courses.size() != selected.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "One or more selected courses do not exist");
        }

        List<StudentCourse> existing = studentCourseRepository.findByStudentId(student.getId());
        Set<Long> alreadyHave = new HashSet<>();
        for (StudentCourse sc : existing) {
            alreadyHave.add(sc.getCourse().getId());
        }

        for (Course course : courses) {
            for (CoursePrerequisite p : course.getPrerequisites()) {
                if (!selected.contains(p.getPrerequisite().getId())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST,
                            course.getCode() + " requires " + p.getPrerequisite().getCode() + " to be selected");
                }
            }
            if (!alreadyHave.contains(course.getId())
                    && studentCourseRepository.countByCourseId(course.getId()) >= course.getCapacity()) {
                throw new ApiException(HttpStatus.CONFLICT, course.getCode() + " is full");
            }
        }

        // courses the student unticked; a graded course cannot be dropped
        List<StudentCourse> removed = new ArrayList<>();
        for (StudentCourse sc : existing) {
            if (!selected.contains(sc.getCourse().getId())) {
                if (sc.getGradeId() != null) {
                    throw new ApiException(HttpStatus.CONFLICT,
                            sc.getCourse().getCode() + " is already graded and cannot be dropped");
                }
                removed.add(sc);
            }
        }

        // only change what changed, so rows that stay keep their grade and comments
        studentCourseRepository.deleteAll(removed);
        for (Course course : courses) {
            if (!alreadyHave.contains(course.getId())) {
                studentCourseRepository.save(new StudentCourse(student, course));
            }
        }
        return courses.stream().map(Course::getId).toList();
    }
}
