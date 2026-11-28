package org.delcom.ifs25048springboottravelplanner;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;

class AppStartupTest {
    @Test
    void mainLoadsConfigurationThenStartsSpring() {
        String[] args = {"--server.port=0"};
        try (MockedStatic<DotEnv> env = Mockito.mockStatic(DotEnv.class);
             MockedStatic<SpringApplication> spring = Mockito.mockStatic(SpringApplication.class)) {
            // Execute the real no-arg wrapper, but never read the project's .env.
            env.when(DotEnv::load).thenCallRealMethod();
            App.main(args);
            env.verify(DotEnv::load);
            env.verify(() -> DotEnv.load(Path.of(".env")));
            spring.verify(() -> SpringApplication.run(App.class, args));
        }
    }
}
