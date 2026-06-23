package com.demo.jpa.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Department entity — has a ONE-TO-MANY with Employee using EAGER fetch.
 *
 * Unlike Author (which uses LAZY), Department loads ALL its employees
 * immediately when the Department is fetched.
 *
 * This is useful to contrast with Author's LAZY loading behavior.
 */
@Entity
@Table(name = "departments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    // EAGER fetch — employees are loaded immediately with the Department
    @OneToMany(mappedBy = "department", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Builder.Default
    private List<Employee> employees = new ArrayList<>();

    public void addEmployee(Employee employee) {
        employees.add(employee);
        employee.setDepartment(this);
    }
}
