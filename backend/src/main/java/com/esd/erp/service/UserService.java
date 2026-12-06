package com.esd.erp.service;

import com.esd.erp.dto.UserDto;
import com.esd.erp.entity.Employee;
import com.esd.erp.entity.Student;
import com.esd.erp.exception.ApiException;
import com.esd.erp.repository.EmployeeRepository;
import com.esd.erp.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    public static final String ADMIN = "ADMIN";
    public static final String STUDENT = "STUDENT";
    public static final String INVALID_LOGIN = "User not registered or invalid credentials";

    private final StudentRepository studentRepository;
    private final EmployeeRepository employeeRepository;

    public UserService(StudentRepository studentRepository, EmployeeRepository employeeRepository) {
        this.studentRepository = studentRepository;
        this.employeeRepository = employeeRepository;
    }

    // Admin = employee of the Admin department, Normal user = student
    public Optional<String> findRole(String email) {
        if (email == null) {
            return Optional.empty();
        }
        Optional<Employee> employee = employeeRepository.findByEmailIgnoreCase(email);
        if (employee.isPresent() && "Admin".equalsIgnoreCase(employee.get().getDepartment().getName())) {
            return Optional.of(ADMIN);
        }
        if (studentRepository.findByEmailIgnoreCase(email).isPresent()) {
            return Optional.of(STUDENT);
        }
        return Optional.empty();
    }

    public UserDto getUser(String email) {
        String role = findRole(email)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, INVALID_LOGIN));
        String name = role.equals(ADMIN)
                ? employeeRepository.findByEmailIgnoreCase(email).get().getFullName()
                : studentRepository.findByEmailIgnoreCase(email).get().getFullName();
        return new UserDto(email, name, role);
    }

    public Student getStudent(String email) {
        return studentRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, INVALID_LOGIN));
    }
}
