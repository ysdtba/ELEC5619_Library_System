package com.example.library.service.impl;

import com.example.library.model.Book;
import com.example.library.repository.BookRepository;
import com.example.library.service.BookService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookServiceImpl implements BookService {

    private final BookRepository repo;

    public BookServiceImpl(BookRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Book> search(String keyword, int page, int size) {
        String k = (keyword == null) ? "" : keyword.trim(); // check everything
        return repo.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
                k, k, k, PageRequest.of(Math.max(page, 0), Math.max(size, 1))
        );
    }

    @Transactional(readOnly = true)
    @Override
    public Book getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Book not found"));
    }

    @Transactional
    @Override
    public Book create(Book incoming) {
        if (incoming.getIsbn() == null || incoming.getIsbn().isBlank()) {    //check that isbn is not empty
            throw new IllegalArgumentException("ISBN is required");
        }
        final String isbn = incoming.getIsbn().trim();

        if (isbn.length() > 20) {
            throw new IllegalArgumentException("ISBN must be ≤ 20 characters");
        }

        int addTotal = (incoming.getCopiesTotal() == null || incoming.getCopiesTotal() < 1)
                ? 1 : incoming.getCopiesTotal();
        int addAvail = (incoming.getCopiesAvailable() == null || incoming.getCopiesAvailable() < 0)
                ? addTotal : incoming.getCopiesAvailable();

        return repo.findByIsbn(isbn)
                .map(exist -> {
                    // Accumulate inventory on existing book
                    int newTotal = (exist.getCopiesTotal() == null ? 0 : exist.getCopiesTotal()) + addTotal;
                    int newAvail = (exist.getCopiesAvailable() == null ? 0 : exist.getCopiesAvailable()) + addAvail;
                    if (newAvail > newTotal) newAvail = newTotal;

                    exist.setCopiesTotal(newTotal);
                    exist.setCopiesAvailable(newAvail);
                    return repo.save(exist);
                })
                .orElseGet(() -> {
                    // Create new book
                    incoming.setIsbn(isbn);
                    incoming.setCopiesTotal(addTotal);
                    incoming.setCopiesAvailable(Math.min(addAvail, addTotal));
                    return repo.save(incoming);
                });
    }

    @Transactional
    @Override
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            // Use 404 semantics; your RestExceptionHandler maps this to 404
            throw new EntityNotFoundException("Book not found");
        }
        repo.deleteById(id);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Book> topPopular(int limit) {
        int size = Math.max(1, limit);
        return repo.findPopularByRating(PageRequest.of(0, size)).getContent();
    }

    @Transactional(readOnly = true)
    @Override
    public List<Book> newAdded(int limit) {
        return repo.findAllByOrderByCreatedAtDesc(PageRequest.of(0, Math.max(limit, 1))).getContent();
    }

    public Page<Book> getBooks(int page, int size) {
        return repo.findAll(PageRequest.of(page, size));
    }
}