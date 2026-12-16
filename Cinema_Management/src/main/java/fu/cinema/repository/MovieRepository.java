package fu.cinema.repository;

import fu.cinema.entity.Movie;
import fu.cinema.enums.MovieStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {
    // Tìm xem có phim nào trùng tên MÀ KHÁC ID với phim hiện tại không
    boolean existsByTitleIgnoreCaseAndMovieIdNot(String title, Long movieId);
    boolean existsByTitleIgnoreCase(String title);
    List<Movie> findByTitleContainingIgnoreCase(String keyword);
    List<Movie> findByStatus(MovieStatus status);

    @Query(value = """
        SELECT m FROM Movie m
        WHERE m.status = COALESCE(:status, m.status)
          AND LOWER(m.title) LIKE LOWER(CONCAT('%', COALESCE(:movieName, ''), '%'))
        """, countQuery = """
        SELECT COUNT(m) FROM Movie m
        WHERE m.status = COALESCE(:status, m.status)
          AND LOWER(m.title) LIKE LOWER(CONCAT('%', COALESCE(:movieName, ''), '%'))
        """)
    Page<Movie> findMoviesForRevenueReport(
            @Param("status") MovieStatus status,
            @Param("movieName") String movieName,
            Pageable pageable
    );
}
