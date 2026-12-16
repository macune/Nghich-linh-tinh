package fu.cinema.config;

import fu.cinema.entity.Account;
import fu.cinema.entity.Branch;
import fu.cinema.repository.AccountRepository;
import fu.cinema.repository.BranchRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DataInitializer dataInitializer;

    @Test
    void shouldSkipSeedingWhenDisabled() {
        ReflectionTestUtils.setField(dataInitializer, "seedDemoData", false);

        dataInitializer.run();

        verifyNoInteractions(branchRepository, accountRepository, passwordEncoder);
    }

    @Test
    void shouldSeedDefaultBranchAndFourAccountsWhenDatabaseIsEmpty() {
        ReflectionTestUtils.setField(dataInitializer, "seedDemoData", true);
        ReflectionTestUtils.setField(dataInitializer, "demoPassword", "customPass!");

        Branch savedBranch = Branch.builder().branchId(1L).branchName("CineFlow Hà Nội").build();
        when(branchRepository.findAll()).thenReturn(Collections.emptyList());
        when(branchRepository.save(any(Branch.class))).thenReturn(savedBranch);
        when(passwordEncoder.encode("customPass!")).thenReturn("encoded-custom");
        when(accountRepository.existsByUsername(anyString())).thenReturn(false);

        dataInitializer.run();

        verify(branchRepository).save(any(Branch.class));
        verify(passwordEncoder).encode("customPass!");
        verify(accountRepository, times(4)).save(any(Account.class));
    }

    @Test
    void shouldNotDuplicateBranchOrAccountsWhenAlreadyPresent() {
        ReflectionTestUtils.setField(dataInitializer, "seedDemoData", true);
        ReflectionTestUtils.setField(dataInitializer, "demoPassword", "123456");

        Branch existingBranch = Branch.builder().branchId(1L).branchName("CineFlow Hà Nội").build();
        when(branchRepository.findAll()).thenReturn(List.of(existingBranch));
        when(passwordEncoder.encode("123456")).thenReturn("encoded");
        when(accountRepository.existsByUsername(anyString())).thenReturn(true);

        dataInitializer.run();

        verify(branchRepository, never()).save(any());
        verify(accountRepository, never()).save(any());
    }
}
