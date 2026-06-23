package com.demo.jpa.dto;

import java.util.List;

public class DepartmentDTO {
    public Long id;
    public String name;
    public List<EmployeeDTO> employees;

    public static class EmployeeDTO {
        public Long id;
        public String name;
        public String role;
    }
}
