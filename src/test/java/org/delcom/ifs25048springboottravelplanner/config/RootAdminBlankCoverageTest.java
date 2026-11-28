package org.delcom.ifs25048springboottravelplanner.config;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IUserRepository;
import org.delcom.ifs25048springboottravelplanner.usecase.AuthUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RootAdminBlankCoverageTest {
    @Test void blankInitialPasswordRejectedBeforeSeeding() throws Exception {
        var users=mock(IUserRepository.class); var auth=mock(AuthUseCase.class);
        when(users.findByUsername("admin")).thenReturn(Optional.empty());
        var runner=new AppConfig().rootAdminInitializer(auth,users," ADMIN ","   ");
        assertTrue(assertThrows(IllegalStateException.class,()->runner.run(new DefaultApplicationArguments(new String[0])))
            .getMessage().contains("ROOT_PASSWORD"));
        verifyNoInteractions(auth);
    }
}
