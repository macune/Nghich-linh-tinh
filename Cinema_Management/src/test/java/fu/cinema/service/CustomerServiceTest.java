package fu.cinema.service;

import fu.cinema.dto.request.ChangePasswordRequest;
import fu.cinema.dto.request.CustomerCreationRequest;
import fu.cinema.dto.request.ResetPasswordRequest;
import fu.cinema.entity.Account;
import fu.cinema.entity.Customer;
import fu.cinema.entity.VerificationToken;
import fu.cinema.enums.AccountStatus;
import fu.cinema.exception.*;
import fu.cinema.mapper.CustomerMapper;
import fu.cinema.repository.AccountRepository;
import fu.cinema.repository.CustomerRepository;
import fu.cinema.repository.VerificationTokenRepository;
import fu.cinema.service.impl.CustomerServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CustomerMapper customerMapper;

    @Mock
    private EmailService emailService;

    @Mock
    private VerificationTokenRepository verificationTokenRepository;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @Test
    void registerShouldCreateInactiveAccountSaveTokenAndSendVerificationEmail() {
        CustomerCreationRequest request = CustomerCreationRequest.builder()
                .username("  user01 ")
                .password("secret123")
                .confirmPassword("secret123")
                .email("  User01@Example.com ")
                .fullName(" Nguyen Van A ")
                .phone(" 0901234567 ")
                .build();

        when(accountRepository.findByUsername("user01")).thenReturn(Optional.empty());
        when(accountRepository.findByEmail("user01@example.com")).thenReturn(Optional.empty());
        when(customerRepository.findByPhone("0901234567")).thenReturn(Optional.empty());
        when(customerMapper.toAccount(request)).thenReturn(new Account());
        when(customerMapper.toCustomer(request)).thenReturn(new Customer());
        when(passwordEncoder.encode("secret123")).thenReturn("hashed-pass");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.register(request);

        assertEquals("Nguyen Van A", result.getFullName());
        assertEquals("0901234567", result.getPhone());
        assertEquals(AccountStatus.INACTIVE, result.getAccount().getStatus());
        assertEquals("hashed-pass", result.getAccount().getPasswordHash());
        assertEquals("user01@example.com", result.getAccount().getEmail());

        verify(verificationTokenRepository).save(any(VerificationToken.class));
        verify(emailService).sendVerificationEmail(eq("user01@example.com"), anyString());
    }

    @Test
    void registerShouldThrowWhenActiveUsernameAlreadyExists() {
        CustomerCreationRequest request = CustomerCreationRequest.builder()
                .username("admin").password("123456").confirmPassword("123456")
                .email("a@b.com").fullName("A").phone("0900000001").build();
        Account existing = Account.builder().username("admin").status(AccountStatus.ACTIVE).build();

        when(accountRepository.findByUsername("admin")).thenReturn(Optional.of(existing));

        CustomerAlreadyExistsException ex = assertThrows(
                CustomerAlreadyExistsException.class, () -> customerService.register(request));
        assertEquals(ErrorCode.USERNAME_ALREADY_EXISTS, ex.getErrorCode());
    }

    @Test
    void registerShouldCleanupInactiveDuplicateAndAllowReregister() {
        CustomerCreationRequest request = CustomerCreationRequest.builder()
                .username("stale").password("123456").confirmPassword("123456")
                .email("stale@example.com").fullName("Stale").phone("0909999999").build();
        Account staleAccount = Account.builder().username("stale").status(AccountStatus.INACTIVE).build();

        when(accountRepository.findByUsername("stale")).thenReturn(Optional.of(staleAccount));
        when(accountRepository.findByEmail("stale@example.com")).thenReturn(Optional.empty());
        when(customerRepository.findByPhone("0909999999")).thenReturn(Optional.empty());
        when(customerMapper.toAccount(request)).thenReturn(new Account());
        when(customerMapper.toCustomer(request)).thenReturn(new Customer());
        when(passwordEncoder.encode("123456")).thenReturn("encoded");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        customerService.register(request);

        verify(verificationTokenRepository).deleteByAccount(staleAccount);
        verify(accountRepository).delete(staleAccount);
        verify(accountRepository).flush();
    }

    @Test
    void verifyEmailShouldActivateAccountAndDeleteToken() {
        Customer customer = Customer.builder().emailVerified(false).build();
        Account account = Account.builder().status(AccountStatus.INACTIVE).customer(customer).build();
        VerificationToken token = VerificationToken.builder()
                .token("tok-1")
                .account(account)
                .expiryDate(LocalDateTime.now().plusMinutes(10))
                .build();

        when(verificationTokenRepository.findByToken("tok-1")).thenReturn(Optional.of(token));

        customerService.verifyEmail("tok-1");

        assertEquals(AccountStatus.ACTIVE, account.getStatus());
        assertTrue(customer.getEmailVerified());
        verify(accountRepository).save(account);
        verify(verificationTokenRepository).delete(token);
    }

    @Test
    void verifyEmailShouldThrowOnExpiredTokenAndCleanupInactiveAccount() {
        Account account = Account.builder().status(AccountStatus.INACTIVE).build();
        VerificationToken expired = VerificationToken.builder()
                .token("expired")
                .account(account)
                .expiryDate(LocalDateTime.now().minusMinutes(1))
                .build();

        when(verificationTokenRepository.findByToken("expired")).thenReturn(Optional.of(expired));

        assertThrows(EmailTokenExpiredException.class, () -> customerService.verifyEmail("expired"));
        verify(verificationTokenRepository).delete(expired);
        verify(accountRepository).delete(account);
    }

    @Test
    void resetPasswordShouldRejectMismatchAndUpdateWhenValid() {
        ResetPasswordRequest mismatch = new ResetPasswordRequest();
        mismatch.setToken("t1");
        mismatch.setPassword("newpass");
        mismatch.setConfirmPassword("other");

        assertThrows(PasswordNotMatchException.class, () -> customerService.resetPassword(mismatch));

        Account account = Account.builder().username("u1").passwordHash("old").build();
        VerificationToken token = VerificationToken.builder()
                .token("t1")
                .account(account)
                .expiryDate(LocalDateTime.now().plusMinutes(5))
                .build();
        ResetPasswordRequest valid = new ResetPasswordRequest();
        valid.setToken("t1");
        valid.setPassword("newpass");
        valid.setConfirmPassword("newpass");

        when(verificationTokenRepository.findByToken("t1")).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("newpass")).thenReturn("encoded-newpass");

        customerService.resetPassword(valid);

        assertEquals("encoded-newpass", account.getPasswordHash());
        verify(accountRepository).save(account);
        verify(verificationTokenRepository).delete(token);
    }

    @Test
    void changePasswordShouldValidateCurrentPasswordAndEncodeNewPassword() {
        Account account = Account.builder().username("u1").passwordHash("stored-hash").build();
        ChangePasswordRequest wrongOld = new ChangePasswordRequest();
        wrongOld.setOldPassword("wrong");
        wrongOld.setNewPassword("new123");
        wrongOld.setConfirmPassword("new123");

        when(accountRepository.findByUsername("u1")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("wrong", "stored-hash")).thenReturn(false);

        assertThrows(AppException.class, () -> customerService.changePassword("u1", wrongOld));

        ChangePasswordRequest ok = new ChangePasswordRequest();
        ok.setOldPassword("correct");
        ok.setNewPassword("new123");
        ok.setConfirmPassword("new123");
        when(passwordEncoder.matches("correct", "stored-hash")).thenReturn(true);
        when(passwordEncoder.encode("new123")).thenReturn("new-hash");

        customerService.changePassword("u1", ok);

        assertEquals("new-hash", account.getPasswordHash());
        verify(accountRepository).save(account);
    }
}
