package com.example.demo.jws_session20_bai1.dto;

import java.util.List;

import com.example.demo.jws_session20_bai1.entity.Employee;
import com.example.demo.jws_session20_bai1.entity.Role;

public record EmployeeProfileResponse(
    Long id,
    String username,
    boolean active,
    List<String> roles
) {
    public static EmployeeProfileResponse from(Employee employee) {
        return new EmployeeProfileResponse(
            employee.getId(),
            employee.getUsername(),
            employee.isActive(),
            employee.getRoles().stream()
                .map(Role::getName)
                .toList()
        );
    }
}
