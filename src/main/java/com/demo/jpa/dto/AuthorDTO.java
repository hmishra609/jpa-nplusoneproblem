package com.demo.jpa.dto;

import java.util.List;

/**
 * Simple DTOs to avoid infinite recursion in JSON serialization
 * (Author -> Books -> Author -> Books -> ...) and to keep responses clean.
 */
public class AuthorDTO {
    public Long id;
    public String name;
    public String email;
    public List<BookDTO> books;

    public static class BookDTO {
        public Long id;
        public String title;
        public String isbn;
        public Double price;
    }
}
