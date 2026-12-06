package com.esd.erp.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "course_id")
    private Long id;

    @Column(name = "course_code")
    private String code;

    private String name;

    private String description;

    private Integer year;

    private String term;

    @ManyToOne
    @JoinColumn(name = "faculty")
    private Employee faculty;

    private Integer credits;

    private Integer capacity;

    @OneToMany(mappedBy = "course")
    private List<CoursePrerequisite> prerequisites = new ArrayList<>();

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Integer getYear() { return year; }
    public String getTerm() { return term; }
    public Employee getFaculty() { return faculty; }
    public Integer getCredits() { return credits; }
    public Integer getCapacity() { return capacity; }
    public List<CoursePrerequisite> getPrerequisites() { return prerequisites; }
}
