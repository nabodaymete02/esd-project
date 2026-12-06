package com.esd.erp.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "course_prerequisite")
public class CoursePrerequisite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne
    @JoinColumn(name = "prerequisite")
    private Course prerequisite;

    private String description;

    public Long getId() { return id; }
    public Course getCourse() { return course; }
    public Course getPrerequisite() { return prerequisite; }
    public String getDescription() { return description; }
}
