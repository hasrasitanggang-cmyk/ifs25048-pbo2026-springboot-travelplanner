package org.delcom.ifs25048springboottravelplanner.config;

import org.delcom.ifs25048springboottravelplanner.adapter.ai.OpenAiTripService;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25048springboottravelplanner.adapter.repository.JdbcTripRepository;
import org.delcom.ifs25048springboottravelplanner.adapter.storage.FileStorage;
import org.delcom.ifs25048springboottravelplanner.adapter.presenter.TripPresenter;
import org.delcom.ifs25048springboottravelplanner.domain.entity.Role;
import org.delcom.ifs25048springboottravelplanner.domain.repository.*;
import org.delcom.ifs25048springboottravelplanner.framework.auth.AuthSession;
import org.delcom.ifs25048springboottravelplanner.usecase.*;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import javax.sql.DataSource;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {
    @TempDir Path temp;

    private AnnotationConfigApplicationContext context(String password) {
        var ctx = new AnnotationConfigApplicationContext();
        ctx.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "app.root-username", "admin", "app.root-password", password,
                "app.upload-dir", temp.toString(), "app.ai.endpoint", "", "app.ai.key", "", "app.ai.model", "")));
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ctx.registerBean(DataSource.class, () -> ds);
        ctx.register(AppConfig.class);
        ctx.refresh();
        return ctx;
    }

    @Test void wiresAllPortsAndUseCases() throws Exception {
        try (var ctx = context("ExampleTestPassword!")) {
            assertInstanceOf(JdbcUserRepository.class, ctx.getBean(IUserRepository.class));
            assertInstanceOf(JdbcTripRepository.class, ctx.getBean(ITripRepository.class));
            assertInstanceOf(OpenAiTripService.class, ctx.getBean(ITripAiService.class));
            assertNotNull(ctx.getBean(TripUseCase.class));
            assertNotNull(ctx.getBean(TripAiUseCase.class));
            assertNotNull(ctx.getBean(UserUseCase.class));
            assertNotNull(ctx.getBean(AuthSession.class));
            assertNotNull(ctx.getBean(FileStorage.class));
            assertNotNull(ctx.getBean(TripPresenter.class));
            assertTrue(ctx.getBean(IUserRepository.class).findAll().isEmpty());
        }
    }

    @Test void seedsRootOnceWithoutResettingPassword() throws Exception {
        try (var ctx = context("ExampleTestPassword!")) {
            var runner = ctx.getBean(ApplicationRunner.class);
            var args = new DefaultApplicationArguments(new String[0]);
            runner.run(args);
            var auth = ctx.getBean(AuthUseCase.class);
            var admin = auth.login("admin", "ExampleTestPassword!");
            assertEquals(Role.ADMIN, admin.role());
            ctx.getBean(UserUseCase.class).changePassword(admin.id(), "ExampleTestPassword!", "NewExamplePassword!");
            runner.run(args);
            assertEquals(admin.id(), auth.login("admin", "NewExamplePassword!").id());
            assertEquals(1, ctx.getBean(IUserRepository.class).findAll().size());
        }
    }

    @Test void rejectsPlaceholderRootPasswordOnFirstStartup() throws Exception {
        try (var ctx = context("CHANGE_ME")) {
            assertThrows(IllegalStateException.class, () -> ctx.getBean(ApplicationRunner.class)
                    .run(new DefaultApplicationArguments(new String[0])));
            assertTrue(ctx.getBean(IUserRepository.class).findAll().isEmpty());
        }
    }
}
