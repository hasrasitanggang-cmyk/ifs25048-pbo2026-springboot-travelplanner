package org.delcom.ifs25048springboottravelplanner.config;

import org.delcom.ifs25048springboottravelplanner.adapter.ai.OpenAiTripService;
import org.delcom.ifs25048springboottravelplanner.adapter.presenter.TripPresenter;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.*;
import org.delcom.ifs25048springboottravelplanner.adapter.security.BCryptPasswordHasher;
import org.delcom.ifs25048springboottravelplanner.adapter.storage.FileStorage;
import org.delcom.ifs25048springboottravelplanner.domain.PasswordHasher;
import org.delcom.ifs25048springboottravelplanner.domain.repository.*;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import javax.sql.DataSource;
import java.time.Clock;
import java.time.ZoneId;

/** Composition root: dependencies point inward through domain ports. */
@Configuration(proxyBeanMethods = false)
public class AppConfig {
    @Bean(initMethod = "initialize")
    public SchemaInitializer schemaInitializer(DataSource dataSource) {
        return new SchemaInitializer(dataSource);
    }

    @Bean
    public IUserRepository userRepository(DataSource dataSource, SchemaInitializer schema) {
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public ITripRepository tripRepository(DataSource dataSource, SchemaInitializer schema) {
        return new JdbcTripRepository(dataSource);
    }

    @Bean
    public IPackingRepository packingRepository(DataSource dataSource, SchemaInitializer schema) {
        return new JdbcPackingRepository(dataSource);
    }

    @Bean
    public PackingUseCase packingUseCase(TripUseCase trips, IPackingRepository packing) {
        return new PackingUseCase(trips, packing);
    }

    @Bean
    public PasswordHasher passwordHasher() { return new BCryptPasswordHasher(); }

    @Bean
    public ITripAiService tripAiService(@Value("${app.ai.endpoint:}") String endpoint,
                                       @Value("${app.ai.key:}") String key,
                                       @Value("${app.ai.model:}") String model) {
        // Do not silently substitute a simulated result when credentials are missing.
        return new OpenAiTripService(endpoint, key, model);
    }

    @Bean
    public Clock travelClock() { return Clock.system(ZoneId.of("Asia/Jakarta")); }

    @Bean
    public AuthUseCase authUseCase(IUserRepository users, PasswordHasher hasher) {
        return new AuthUseCase(users, hasher);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository users, PasswordHasher hasher) {
        return new UserUseCase(users, hasher);
    }

    @Bean
    public TripUseCase tripUseCase(ITripRepository trips, IUserRepository users, Clock clock) {
        return new TripUseCase(trips, users, clock);
    }

    @Bean
    public TripAiUseCase tripAiUseCase(ITripAiService ai, IUserRepository users) {
        return new TripAiUseCase(ai, users);
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String directory) {
        return new FileStorage(directory);
    }

    @Bean
    public org.delcom.ifs25048springboottravelplanner.framework.media.ImageManager imageManager(
            FileStorage storage, TripUseCase trips, UserUseCase users) {
        return new org.delcom.ifs25048springboottravelplanner.framework.media.ImageManager(storage,trips,users);
    }

    @Bean
    public TripPresenter tripPresenter() { return new TripPresenter(); }

    @Bean
    public AuthSession authSession(AuthUseCase auth, IUserRepository users) {
        return new AuthSession(auth, users);
    }

    @Bean
    public ApplicationRunner rootAdminInitializer(AuthUseCase auth, IUserRepository users,
            @Value("${app.root-username:admin}") String username,
            @Value("${app.root-password:}") String password) {
        return args -> {
            String normalized = username.trim().toLowerCase(java.util.Locale.ROOT);
            if (users.findByUsername(normalized).isEmpty()
                    && (password.isBlank() || "CHANGE_ME".equals(password))) {
                throw new IllegalStateException("Set a strong ROOT_PASSWORD in .env before first startup.");
            }
            // Existing admin is not reset; a conflicting normal user is rejected by the use case.
            auth.ensureRootAdmin(username, password);
        };
    }
}
