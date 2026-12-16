package fu.cinema.controller;

import fu.cinema.controller.common.AuthController;
import fu.cinema.dto.request.CustomerCreationRequest;
import fu.cinema.dto.request.LoginRequest;
import fu.cinema.exception.AppException;
import fu.cinema.exception.CustomerAlreadyExistsException;
import fu.cinema.exception.ErrorCode;
import fu.cinema.security.JwtAuthenticationFilter;
import fu.cinema.security.JwtService;
import fu.cinema.service.CustomerService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private CustomerService customerService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthController authController;

    private Model model;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        model = new ConcurrentModel();
        ReflectionTestUtils.setField(authController, "cookieSecure", false);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void showLoginFormShouldReturnLoginViewWhenUnauthenticated() {
        String view = authController.showLoginForm(model);

        assertEquals("common/login", view);
        assertTrue(model.containsAttribute("loginRequest"));
    }

    @Test
    void showLoginFormShouldRedirectHomeWhenAlreadyAuthenticated() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "customer01", null, Collections.singletonList(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertEquals("redirect:/", authController.showLoginForm(model));
    }

    @Test
    void processLoginShouldRedirectCustomerAndHonorCookieSecureFlag() {
        ReflectionTestUtils.setField(authController, "cookieSecure", true);
        LoginRequest request = LoginRequest.builder()
                .username("customer01")
                .password("123456")
                .rememberMe(true)
                .build();
        BindingResult bindingResult = new BeanPropertyBindingResult(request, "loginRequest");
        MockHttpServletResponse response = new MockHttpServletResponse();

        User userDetails = new User("customer01", "hash",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateToken("customer01", "ROLE_CUSTOMER")).thenReturn("jwt-token-value");
        when(jwtService.getExpirationTime()).thenReturn(86_400_000L);

        String view = authController.processLogin(request, bindingResult, response, model);

        assertEquals("redirect:/customer/dashboard", view);
        Cookie cookie = response.getCookie(JwtAuthenticationFilter.JWT_COOKIE_NAME);
        assertNotNull(cookie);
        assertEquals("jwt-token-value", cookie.getValue());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.getSecure());
        assertEquals(86400, cookie.getMaxAge());
    }

    @Test
    void processLoginShouldRedirectAdminManagerAndStaffToOwnDashboards() {
        assertRoleRedirect("ROLE_ADMIN", "redirect:/admin/dashboard");
        assertRoleRedirect("ROLE_MANAGER", "redirect:/manager/dashboard");
        assertRoleRedirect("ROLE_STAFF", "redirect:/staff/dashboard");
    }

    private void assertRoleRedirect(String role, String expectedRedirect) {
        SecurityContextHolder.clearContext();
        LoginRequest request = LoginRequest.builder().username("user").password("123456").build();
        BindingResult bindingResult = new BeanPropertyBindingResult(request, "loginRequest");
        MockHttpServletResponse response = new MockHttpServletResponse();

        User userDetails = new User("user", "hash", Collections.singletonList(new SimpleGrantedAuthority(role)));
        Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateToken("user", role)).thenReturn("token");

        assertEquals(expectedRedirect, authController.processLogin(request, bindingResult, response, new ConcurrentModel()));
    }

    @Test
    void processLoginShouldShowErrorOnBadCredentials() {
        LoginRequest request = LoginRequest.builder().username("u").password("p").build();
        BindingResult br = new BeanPropertyBindingResult(request, "loginRequest");

        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertEquals("common/login", authController.processLogin(request, br, new MockHttpServletResponse(), model));
        assertEquals("Tên đăng nhập hoặc mật khẩu không chính xác!", model.getAttribute("errorMessage"));
    }

    @Test
    void processLoginShouldShowErrorOnDisabledAccount() {
        LoginRequest request = LoginRequest.builder().username("u").password("p").build();
        BindingResult br = new BeanPropertyBindingResult(request, "loginRequest");

        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("disabled"));

        assertEquals("common/login", authController.processLogin(request, br, new MockHttpServletResponse(), model));
        assertTrue(String.valueOf(model.getAttribute("errorMessage")).contains("chưa được kích hoạt"));
    }

    @Test
    void processLoginShouldShowErrorOnLockedAccount() {
        LoginRequest request = LoginRequest.builder().username("u").password("p").build();
        BindingResult br = new BeanPropertyBindingResult(request, "loginRequest");

        when(authenticationManager.authenticate(any())).thenThrow(new LockedException("locked"));

        assertEquals("common/login", authController.processLogin(request, br, new MockHttpServletResponse(), model));
        assertTrue(String.valueOf(model.getAttribute("errorMessage")).contains("bị khóa"));
    }

    @Test
    void logoutShouldExpireJwtCookieWithSecureFlagAndClearContext() {
        ReflectionTestUtils.setField(authController, "cookieSecure", true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        String view = authController.logout(request, response);

        assertEquals("redirect:/login?logout=true", view);
        Cookie cookie = response.getCookie(JwtAuthenticationFilter.JWT_COOKIE_NAME);
        assertNotNull(cookie);
        assertEquals(0, cookie.getMaxAge());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.getSecure());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void showRegisterFormShouldReturnCommonRegister() {
        assertEquals("common/register", authController.showRegisterForm(model));
        assertTrue(model.containsAttribute("customerCreationRequest"));
    }

    @Test
    void processRegisterShouldRejectMismatchedPasswordAndDuplicateUsername() {
        CustomerCreationRequest mismatch = CustomerCreationRequest.builder()
                .username("newuser").password("123456").confirmPassword("654321").build();
        BindingResult br1 = new BeanPropertyBindingResult(mismatch, "customerCreationRequest");
        assertEquals("common/register", authController.processRegister(mismatch, br1, model, new RedirectAttributesModelMap()));
        assertTrue(br1.hasFieldErrors("confirmPassword"));

        CustomerCreationRequest dup = CustomerCreationRequest.builder()
                .username("existing").password("123456").confirmPassword("123456").build();
        BindingResult br2 = new BeanPropertyBindingResult(dup, "customerCreationRequest");
        when(customerService.register(dup))
                .thenThrow(new CustomerAlreadyExistsException(ErrorCode.USERNAME_ALREADY_EXISTS));

        assertEquals("common/register", authController.processRegister(dup, br2, model, new RedirectAttributesModelMap()));
        assertTrue(br2.hasFieldErrors("username"));
    }

    @Test
    void processRegisterSuccessShouldRedirectToLoginWithFlashMessage() {
        CustomerCreationRequest req = CustomerCreationRequest.builder()
                .username("newuser").password("123456").confirmPassword("123456").build();
        BindingResult br = new BeanPropertyBindingResult(req, "customerCreationRequest");
        RedirectAttributesModelMap redirectAttrs = new RedirectAttributesModelMap();

        String view = authController.processRegister(req, br, model, redirectAttrs);

        assertEquals("redirect:/login", view);
        assertTrue(redirectAttrs.getFlashAttributes().containsKey("successMessage"));
        verify(customerService).register(req);
    }

    @Test
    void verifyEmailShouldHandleSuccessAndFailure() {
        RedirectAttributesModelMap okAttrs = new RedirectAttributesModelMap();
        assertEquals("redirect:/login", authController.verifyEmail("valid-token", okAttrs));
        assertTrue(okAttrs.getFlashAttributes().containsKey("successMessage"));

        doThrow(new AppException("Token không hợp lệ")).when(customerService).verifyEmail("bad-token");
        RedirectAttributesModelMap errAttrs = new RedirectAttributesModelMap();
        assertEquals("redirect:/login", authController.verifyEmail("bad-token", errAttrs));
        assertEquals("Token không hợp lệ", errAttrs.getFlashAttributes().get("errorMessage"));
    }
}
