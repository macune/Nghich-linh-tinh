package fu.cinema.repository;

import fu.cinema.entity.Payment;
import fu.cinema.enums.PaymentMethod;
import fu.cinema.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query(value = """
        SELECT p
        FROM Payment p
        JOIN p.booking b
        WHERE p.status = :status
          AND EXISTS (
              SELECT 1 FROM Ticket t
              WHERE t.booking = b AND t.showtime.showtimeId = :showtimeId
          )
          AND p.paymentMethod = COALESCE(:paymentMethod, p.paymentMethod)
          AND p.transactionTime >= COALESCE(:startTime, p.transactionTime)
          AND p.transactionTime < COALESCE(:endTime, {ts '9999-12-31 23:59:59'})
        ORDER BY p.transactionTime DESC
        """, countQuery = """
        SELECT COUNT(p)
        FROM Payment p
        JOIN p.booking b
        WHERE p.status = :status
          AND EXISTS (
              SELECT 1 FROM Ticket t
              WHERE t.booking = b AND t.showtime.showtimeId = :showtimeId
          )
          AND p.paymentMethod = COALESCE(:paymentMethod, p.paymentMethod)
          AND p.transactionTime >= COALESCE(:startTime, p.transactionTime)
          AND p.transactionTime < COALESCE(:endTime, {ts '9999-12-31 23:59:59'})
        """)
    Page<Payment> findPaymentsByShowtime(
            @Param("showtimeId") Long showtimeId,
            @Param("status") PaymentStatus status,
            @Param("paymentMethod") PaymentMethod paymentMethod,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable
    );

    @Query("""
        SELECT p
        FROM Payment p
        JOIN p.booking b
        WHERE p.status = :status
          AND EXISTS (
              SELECT 1 FROM Ticket t
              WHERE t.booking = b AND t.showtime.showtimeId = :showtimeId
          )
          AND p.paymentMethod = COALESCE(:paymentMethod, p.paymentMethod)
          AND p.transactionTime >= COALESCE(:startTime, p.transactionTime)
          AND p.transactionTime < COALESCE(:endTime, {ts '9999-12-31 23:59:59'})
        ORDER BY p.transactionTime DESC
        """)
    List<Payment> findAllPaymentsByShowtime(
            @Param("showtimeId") Long showtimeId,
            @Param("status") PaymentStatus status,
            @Param("paymentMethod") PaymentMethod paymentMethod,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    @Query("""
        SELECT DISTINCT p
        FROM Payment p
        JOIN p.booking b
        LEFT JOIN b.tickets t
        LEFT JOIN t.showtime s
        LEFT JOIN s.hall h
        LEFT JOIN b.account a
        LEFT JOIN a.staff st
        WHERE p.status = :status
          AND (
              h.branch.branchId = :branchId
              OR (t IS NULL AND st.branch.branchId = :branchId)
          )
          AND COALESCE(s.startTime, p.transactionTime) >= COALESCE(:startTime, COALESCE(s.startTime, p.transactionTime))
          AND COALESCE(s.startTime, p.transactionTime) < COALESCE(:endTime, {ts '9999-12-31 23:59:59'})
        ORDER BY p.transactionTime DESC
        """)
    List<Payment> findSuccessfulPaymentsByBranchAndTime(
            @Param("branchId") Long branchId,
            @Param("status") PaymentStatus status,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    @Query("""
        SELECT DISTINCT p
        FROM Payment p
        JOIN p.booking b
        LEFT JOIN b.tickets t
        LEFT JOIN t.showtime s
        LEFT JOIN s.hall h
        LEFT JOIN b.account a
        LEFT JOIN a.staff st
        WHERE p.status = :status
          AND (
              COALESCE(:branchId, -1L) = -1L
              OR h.branch.branchId = :branchId
              OR (t IS NULL AND st.branch.branchId = :branchId)
          )
          AND p.transactionTime >= COALESCE(:startTime, p.transactionTime)
          AND p.transactionTime < COALESCE(:endTime, {ts '9999-12-31 23:59:59'})
        ORDER BY p.transactionTime DESC
        """)
    List<Payment> findSuccessfulPaymentsForAdmin(
            @Param("branchId") Long branchId,
            @Param("status") PaymentStatus status,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    Optional<Payment> findByBooking_BookingId(Long bookingId);
}
