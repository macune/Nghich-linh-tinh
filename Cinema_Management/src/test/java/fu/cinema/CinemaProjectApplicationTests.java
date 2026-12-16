package fu.cinema;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CinemaProjectApplicationTests {

    @Test
    void applicationClassShouldHaveRequiredSpringBootAnnotations() {
        assertTrue(CinemaProjectApplication.class.isAnnotationPresent(SpringBootApplication.class));
        assertTrue(CinemaProjectApplication.class.isAnnotationPresent(EnableAsync.class));
        assertTrue(CinemaProjectApplication.class.isAnnotationPresent(EnableScheduling.class));
    }
}
