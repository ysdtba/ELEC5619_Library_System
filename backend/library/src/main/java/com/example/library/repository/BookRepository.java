package com.example.library.repository;

import com.example.library.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    // Search: title, author, ISBN
    Page<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(
            String title, String author, String isbn, Pageable pageable
    ); // = WHERE LOWER(title) LIKE %k% OR LOWER(author) LIKE %k% OR LOWER(isbn) LIKE %k%

    // New Added：In reverse order of creation time
    Page<Book> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // Top Popular
    @Query(
            value = """
            select b
            from Book b
            left join Rating r on r.book = b
            group by b
            order by coalesce(avg(r.score), 0) desc,
                     count(r) desc,
                     max(b.createdAt) desc
        """,
            countQuery = "select count(b) from Book b"
    )
    Page<Book> findPopularByRating(Pageable pageable);

    boolean existsByIsbn(String isbn);

    Optional<Book> findByIsbn(String isbn);
}
