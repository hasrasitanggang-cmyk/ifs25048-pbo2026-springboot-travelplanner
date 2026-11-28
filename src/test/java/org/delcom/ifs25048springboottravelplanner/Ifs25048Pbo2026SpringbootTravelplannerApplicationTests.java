package org.delcom.ifs25048springboottravelplanner;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.delcom.ifs25048springboottravelplanner.usecase.AuthUseCase;
import org.delcom.ifs25048springboottravelplanner.domain.entity.Role;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
    classes = App.class,
    properties = {
        "spring.datasource.url=jdbc:h2:mem:travelplanner_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=never",
        "app.root-username=testadmin",
        "app.root-password=TestOnlyPassword123!",
        "app.upload-dir=target/test-uploads",
        "app.ai.endpoint=",
        "app.ai.key=",
        "app.ai.model=",
        "vaadin.launch-browser=false"
    }
)
class Ifs25048Pbo2026SpringbootTravelplannerApplicationTests {

    @Autowired
    private AuthUseCase authUseCase;

    @Test
    void contextLoads() throws Exception {
        var admin = authUseCase.login(
            "testadmin",
            "TestOnlyPassword123!"
        );

        assertEquals(Role.ADMIN, admin.role());
    }
}
