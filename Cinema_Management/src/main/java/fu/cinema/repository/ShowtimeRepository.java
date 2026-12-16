package fu.cinema.repository;

import fu.cinema.entity.Showtime;
import fu.cinema.enums.ShowtimeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    @Query(value = """
        SELECT s FROM Showtime s
        WHERE s.movie.movieId = :movieId
          AND s.hall.branch.branchId = COALESCE(:branchId, s.hall.branch.branchId)
          AND s.startTime >= COALESCE(:startTime, s.startTime)
          AND s.startTime < COALESCE(:endTime, {ts '9999-12-31 23:59:59'})
        """, countQuery = """
        SELECT COUNT(s) FROM Showtime s
        WHERE s.movie.movieId = :movieId
          AND s.hall.branch.branchId = COALESCE(:branchId, s.hall.branch.branchId)
          AND s.startTime >= COALESCE(:startTime, s.startTime)
          AND s.startTime < COALESCE(:endTime, {ts '9999-12-31 23:59:59'})
        """)
    Page<Showtime> findShowtimesForRevenueReport(
            @Param("movieId") Long movieId,
            @Param("branchId") Long branchId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable
    );

    @Query(value = """
        SELECT s FROM Showtime s
        JOIN FETCH s.hall h
        JOIN FETCH s.movie m
        WHERE h.branch.branchId = :branchId
          AND h.hallId = COALESCE(:hallId, h.hallId)
          AND s.status = COALESCE(:status, s.status)
          AND s.startTime >= COALESCE(:startDate, s.startTime)
          AND s.startTime < COALESCE(:endDate, {ts '9999-12-31 23:59:59'})
          AND MONTH(s.startTime) = COALESCE(:month, MONTH(s.startTime))
          AND YEAR(s.startTime) = COALESCE(:year, YEAR(s.startTime))
        ORDER BY s.startTime DESC
        """, countQuery = """
        SELECT COUNT(s) FROM Showtime s
        JOIN s.hall h
        WHERE h.branch.branchId = :branchId
          AND h.hallId = COALESCE(:hallId, h.hallId)
          AND s.status = COALESCE(:status, s.status)
          AND s.startTime >= COALESCE(:startDate, s.startTime)
          AND s.startTime < COALESCE(:endDate, {ts '9999-12-31 23:59:59'})
          AND MONTH(s.startTime) = COALESCE(:month, MONTH(s.startTime))
          AND YEAR(s.startTime) = COALESCE(:year, YEAR(s.startTime))
        """)
    Page<Showtime> findShowtimesForManagerSchedule(
            @Param("branchId") Long branchId,
            @Param("hallId") Long hallId,
            @Param("status") ShowtimeStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("month") Integer month,
            @Param("year") Integer year,
            Pageable pageable
    );

    List<Showtime> findByHall_HallIdAndStartTimeLessThanAndEndTimeGreaterThanAndStatusNot(
            Long hallId,
            LocalDateTime endTime,
            LocalDateTime startTime,
            ShowtimeStatus status
    );

    List<Showtime> findByHall_Branch_BranchIdOrderByStartTimeAsc(Long branchId);

    List<Showtime> findByHall_HallIdAndStatusNot(Long hallId, ShowtimeStatus status);

    List<Showtime> findByHall_HallIdAndShowtimeIdNotAndStartTimeLessThanAndEndTimeGreaterThanAndStatusNot(
            Long hallId,
            Long showtimeId,
            LocalDateTime endTime,
            LocalDateTime startTime,
            ShowtimeStatus status
    );

    @Query("SELECT s FROM Showtime s " +
            "WHERE s.movie.movieId = :movieId " +
            "AND s.hall.branch.branchId = COALESCE(:branchId, s.hall.branch.branchId) " +
            "AND s.startTime >= :now " +
            "ORDER BY s.startTime ASC")
    List<Showtime> findAvailableShowtimes(
            @Param("movieId") Long movieId,
            @Param("branchId") Long branchId,
            @Param("now") LocalDateTime now
    );

    List<Showtime> findByMovie_MovieIdAndStartTimeAfterAndStatusNotOrderByStartTimeAsc(
            Long movieId,
            LocalDateTime now,
            ShowtimeStatus status
    );

    List<Showtime> findByHall_Branch_BranchIdAndStartTimeBetweenAndStatusNotOrderByStartTimeAsc(
            Long branchId,
            LocalDateTime start,
            LocalDateTime end,
            ShowtimeStatus status
    );

    @Modifying
    @Query("""
        UPDATE Showtime s
        SET s.status = :completed
        WHERE s.status IN (:scheduled, :showing)
        AND s.endTime <= :now
        """)
    int updateCompletedShowtimes(
            @Param("now") LocalDateTime now,
            @Param("scheduled") ShowtimeStatus scheduled,
            @Param("showing") ShowtimeStatus showing,
            @Param("completed") ShowtimeStatus completed
    );

    @Modifying
    @Query("""
        UPDATE Showtime s
        SET s.status = :showing
        WHERE s.status = :scheduled
        AND s.startTime <= :now
        AND s.endTime > :now
        """)
    int updateShowingShowtimes(
            @Param("now") LocalDateTime now,
            @Param("scheduled") ShowtimeStatus scheduled,
            @Param("showing") ShowtimeStatus showing
    );

    boolean existsByHall_Branch_BranchId(Long branchId);

    boolean existsByHall_Branch_BranchIdAndStatusIn(Long branchId, Collection<ShowtimeStatus> statuses);
}
