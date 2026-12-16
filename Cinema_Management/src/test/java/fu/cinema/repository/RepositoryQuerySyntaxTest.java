package fu.cinema.repository;

import fu.cinema.entity.*;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.dialect.PostgreSQLDialect;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.query.hql.HqlTranslator;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RepositoryQuerySyntaxTest {

    private static final Pattern UNTYPED_PARAM_IS_NULL = Pattern.compile(":[a-zA-Z0-9_]+\\s+IS\\s+NULL", Pattern.CASE_INSENSITIVE);

    @Test
    void allRepositoryJpqlQueriesShouldTranslateCleanlyForPostgreSqlWithoutUntypedNullChecks() {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting(AvailableSettings.DIALECT, PostgreSQLDialect.class.getName())
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
                .build();

        try {
            MetadataSources sources = new MetadataSources(registry)
                    .addAnnotatedClass(Account.class)
                    .addAnnotatedClass(Booking.class)
                    .addAnnotatedClass(BookingFnB.class)
                    .addAnnotatedClass(Branch.class)
                    .addAnnotatedClass(BranchStock.class)
                    .addAnnotatedClass(Customer.class)
                    .addAnnotatedClass(FnBItem.class)
                    .addAnnotatedClass(Hall.class)
                    .addAnnotatedClass(Invoice.class)
                    .addAnnotatedClass(Movie.class)
                    .addAnnotatedClass(Notification.class)
                    .addAnnotatedClass(Payment.class)
                    .addAnnotatedClass(PaymentTransaction.class)
                    .addAnnotatedClass(Promotion.class)
                    .addAnnotatedClass(Seat.class)
                    .addAnnotatedClass(Showtime.class)
                    .addAnnotatedClass(Staff.class)
                    .addAnnotatedClass(Ticket.class)
                    .addAnnotatedClass(VerificationToken.class);

            try (SessionFactory sf = sources.buildMetadata().buildSessionFactory()) {
                SessionFactoryImplementor sfi = sf.unwrap(SessionFactoryImplementor.class);
                HqlTranslator translator = sfi.getQueryEngine().getHqlTranslator();

                List<Class<?>> repos = List.of(
                        PaymentRepository.class,
                        BookingFnBRepository.class,
                        MovieRepository.class,
                        ShowtimeRepository.class,
                        TicketRepository.class,
                        BookingRepository.class
                );

                for (Class<?> repo : repos) {
                    for (Method method : repo.getDeclaredMethods()) {
                        Query query = method.getAnnotation(Query.class);
                        if (query == null || query.nativeQuery()) {
                            continue;
                        }
                        validateQuery(translator, repo.getSimpleName() + "." + method.getName(), query.value());
                        if (!query.countQuery().isBlank()) {
                            validateQuery(translator, repo.getSimpleName() + "." + method.getName() + " (countQuery)", query.countQuery());
                        }
                    }
                }
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }

    private void validateQuery(HqlTranslator translator, String label, String jpql) {
        assertFalse(
                UNTYPED_PARAM_IS_NULL.matcher(jpql).find(),
                "Found untyped ':param IS NULL' in " + label + " which fails on PostgreSQL"
        );
        assertDoesNotThrow(
                () -> translator.translate(jpql, null),
                "Hibernate PostgreSQL translation failed for " + label
        );
    }
}
