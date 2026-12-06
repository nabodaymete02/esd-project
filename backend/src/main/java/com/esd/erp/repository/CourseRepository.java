package com.esd.erp.repository;

import com.esd.erp.entity.Course;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.Collection;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findAllByOrderByCodeAsc();

    // Locks the course rows until the transaction ends, so two students
    // cannot both take the last seat. Ordered by id to avoid deadlocks.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Course c where c.id in :ids order by c.id")
    List<Course> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);
}
