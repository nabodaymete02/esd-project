package com.esd.erp.controller;

import com.esd.erp.dto.SelectionRequest;
import com.esd.erp.entity.Student;
import com.esd.erp.service.RegistrationService;
import com.esd.erp.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;
    private final UserService userService;

    public RegistrationController(RegistrationService registrationService, UserService userService) {
        this.registrationService = registrationService;
        this.userService = userService;
    }

    @GetMapping("/me")
    public List<Long> mySelection(@AuthenticationPrincipal Jwt jwt) {
        Student student = userService.getStudent(jwt.getClaimAsString("email"));
        return registrationService.getSelectedCourseIds(student);
    }

    @PutMapping("/me")
    public List<Long> saveSelection(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SelectionRequest request) {
        Student student = userService.getStudent(jwt.getClaimAsString("email"));
        return registrationService.saveSelection(student, request.courseIds());
    }
}
