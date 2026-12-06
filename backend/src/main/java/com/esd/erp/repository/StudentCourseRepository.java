package com.esd.erp.repository;

import com.esd.erp.entity.StudentCourse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudentCourseRepository extends JpaRepository<StudentCourse, Long> {

    List<StudentCourse> findByStudentId(Long studentId);

    List<StudentCourse> findByCourseIdOrderByStudentRollNumberAsc(Long courseId);

    long countByCourseId(Long courseId);

    @Query("select sc.course.id, count(sc) from StudentCourse sc group by sc.course.id")
    List<Object[]> countPerCourse();
}
