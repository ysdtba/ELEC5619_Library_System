package com.example.library.service;

import com.example.library.model.Book;
import org.springframework.data.domain.Page;

import java.util.List;

public interface BookService {
    Page<Book> search(String keyword, int page, int size);
    Book getById(Long id);
    Book create(Book book);
    void delete(Long id);
    List<Book> topPopular(int limit);
    List<Book> newAdded(int limit);
    public Page<Book> getBooks(int page, int size);
}
