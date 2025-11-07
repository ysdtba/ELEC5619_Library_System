package com.example.library.service;

import com.example.library.model.Book;
import com.example.library.repository.BookRepository;
import com.example.library.service.impl.BookServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link BookServiceImpl}.
 * Covers all branches of create(), delete(), and retrieval logic.
 */
class BookServiceTests {

    private BookRepository repo;
    private BookServiceImpl service;

    @BeforeEach
    void setUp() {
        repo = mock(BookRepository.class);
        service = new BookServiceImpl(repo);
    }

    // ---------- 1) search ----------
    @Test
    void testSearchWithKeyword() {
        Book b = new Book();
        b.setTitle("Java");

        Page<Book> page = new PageImpl<>(List.of(b));
        when(repo.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
                eq("java"), eq("java"), eq("java"), any(PageRequest.class)))
                .thenReturn(page);

        Page<Book> result = service.search("java", 0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals("Java", result.getContent().get(0).getTitle());
        verify(repo).findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
                eq("java"), eq("java"), eq("java"), any(PageRequest.class));
    }

    @Test
    void testSearchWithNullKeyword() {
        when(repo.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
                eq(""), eq(""), eq(""), any(PageRequest.class)))
                .thenReturn(Page.empty());

        Page<Book> result = service.search(null, 0, 10);
        assertNotNull(result);
        verify(repo).findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
                eq(""), eq(""), eq(""), any(PageRequest.class));
    }

    // ---------- 2) getById ----------
    @Test
    void testGetByIdFound() {
        Book b = new Book();
        b.setBookId(1L);
        when(repo.findById(1L)).thenReturn(Optional.of(b));

        Book result = service.getById(1L);
        assertEquals(1L, result.getBookId());
    }

    @Test
    void testGetByIdNotFound() {
        when(repo.findById(2L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.getById(2L));
    }

    // ---------- 3) create ----------
    @Test
    void testCreateNewBook() {
        Book b = new Book();
        b.setIsbn("12345");
        b.setCopiesTotal(2);
        b.setCopiesAvailable(2);

        when(repo.findByIsbn("12345")).thenReturn(Optional.empty());
        when(repo.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book result = service.create(b);

        assertEquals("12345", result.getIsbn());
        assertEquals(2, result.getCopiesTotal());
        assertEquals(2, result.getCopiesAvailable());
        verify(repo).save(any(Book.class));
    }

    @Test
    void testCreateWithExistingBook() {
        Book existing = new Book();
        existing.setIsbn("999");
        existing.setCopiesTotal(5);
        existing.setCopiesAvailable(3);

        Book incoming = new Book();
        incoming.setIsbn("999");
        incoming.setCopiesTotal(2);
        incoming.setCopiesAvailable(2);

        when(repo.findByIsbn("999")).thenReturn(Optional.of(existing));
        when(repo.save(existing)).thenReturn(existing);

        Book result = service.create(incoming);

        assertEquals(7, result.getCopiesTotal());
        assertEquals(5, result.getCopiesAvailable());
        verify(repo).save(existing);
    }

    @Test
    void testCreateWithEmptyIsbn() {
        Book b = new Book();
        b.setIsbn("   "); // blank
        assertThrows(IllegalArgumentException.class, () -> service.create(b));
    }

    @Test
    void testCreateWithNullIsbn() {
        Book b = new Book();
        b.setIsbn(null);
        assertThrows(IllegalArgumentException.class, () -> service.create(b));
    }

    @Test
    void testCreateWithLongIsbn() {
        Book b = new Book();
        b.setIsbn("a".repeat(21));
        assertThrows(IllegalArgumentException.class, () -> service.create(b));
    }

    @Test
    void testCreateAdjustsCopiesWhenAvailableGreaterThanTotal() {
        Book existing = new Book();
        existing.setIsbn("abc");
        existing.setCopiesTotal(2);
        existing.setCopiesAvailable(1);

        Book incoming = new Book();
        incoming.setIsbn("abc");
        incoming.setCopiesTotal(5);
        incoming.setCopiesAvailable(10); // 超出总数

        when(repo.findByIsbn("abc")).thenReturn(Optional.of(existing));
        when(repo.save(existing)).thenReturn(existing);

        Book result = service.create(incoming);

        assertTrue(result.getCopiesAvailable() <= result.getCopiesTotal());
        verify(repo).save(existing);
    }

    // ---------- 4) delete ----------
    @Test
    void testDeleteExists() {
        when(repo.existsById(1L)).thenReturn(true);
        doNothing().when(repo).deleteById(1L);

        service.delete(1L);

        verify(repo).deleteById(1L);
    }

    @Test
    void testDeleteNotExists() {
        when(repo.existsById(1L)).thenReturn(false);
        assertThrows(EntityNotFoundException.class, () -> service.delete(1L));
    }

    // ---------- 5) topPopular ----------
    @Test
    void testTopPopular() {
        Book b = new Book();
        b.setTitle("Popular");

        Page<Book> page = new PageImpl<>(List.of(b));
        when(repo.findPopularByRating(any(PageRequest.class))).thenReturn(page);

        List<Book> list = service.topPopular(5);
        assertEquals(1, list.size());
        assertEquals("Popular", list.get(0).getTitle());
        verify(repo).findPopularByRating(any(PageRequest.class));
    }

    // ---------- 6) newAdded ----------
    @Test
    void testNewAdded() {
        Book b = new Book();
        b.setTitle("New Book");

        Page<Book> page = new PageImpl<>(List.of(b));
        when(repo.findAllByOrderByCreatedAtDesc(any(PageRequest.class))).thenReturn(page);

        List<Book> list = service.newAdded(3);
        assertEquals(1, list.size());
        assertEquals("New Book", list.get(0).getTitle());
        verify(repo).findAllByOrderByCreatedAtDesc(any(PageRequest.class));
    }

    // ---------- 7) getBooks ----------
    @Test
    void testGetBooks() {
        Book b = new Book();
        b.setTitle("Any Book");

        Page<Book> page = new PageImpl<>(List.of(b));
        when(repo.findAll(any(PageRequest.class))).thenReturn(page);

        Page<Book> result = service.getBooks(0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals("Any Book", result.getContent().get(0).getTitle());
        verify(repo).findAll(any(PageRequest.class));
    }
}
