package fu.cinema.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleInvalidMovieDataShouldRedirectToRefererOrFallbackMovies() {
        MockHttpServletRequest reqWithReferer = new MockHttpServletRequest();
        reqWithReferer.addHeader("Referer", "/admin/movies/add");
        RedirectAttributesModelMap attrs1 = new RedirectAttributesModelMap();

        String view1 = handler.handleInvalidMovieData(new InvalidMovieDataException("Tên phim không hợp lệ"), reqWithReferer, attrs1);
        assertEquals("redirect:/admin/movies/add", view1);
        assertEquals("Tên phim không hợp lệ", attrs1.getFlashAttributes().get("errorMessage"));

        RedirectAttributesModelMap attrs2 = new RedirectAttributesModelMap();
        String view2 = handler.handleInvalidMovieData(new InvalidMovieDataException("Lỗi"), new MockHttpServletRequest(), attrs2);
        assertEquals("redirect:/movies", view2);
    }

    @Test
    void handleIllegalArgumentShouldRedirectToRefererOrFallbackMovies() {
        RedirectAttributesModelMap attrs = new RedirectAttributesModelMap();
        String view = handler.handleIllegalArgument(new IllegalArgumentException("Tham số sai"), new MockHttpServletRequest(), attrs);

        assertEquals("redirect:/movies", view);
        assertEquals("Tham số sai", attrs.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void handleAppExceptionShouldReturnCommonErrorView() {
        ModelAndView mav = handler.handleAppException(new AppException("Không tìm thấy đơn đặt vé"));

        assertEquals("common/error", mav.getViewName());
        assertEquals("Không tìm thấy đơn đặt vé", mav.getModel().get("errorMessage"));
    }

    @Test
    void handleGenericExceptionShouldReturnErrorTitleAndDetails() {
        ModelAndView mav = handler.handleGenericException(new RuntimeException("DB timeout"));

        assertEquals("common/error", mav.getViewName());
        assertEquals("RuntimeException", mav.getModel().get("errorTitle"));
        assertEquals("Chi tiết lỗi: DB timeout", mav.getModel().get("errorMessage"));
    }
}
