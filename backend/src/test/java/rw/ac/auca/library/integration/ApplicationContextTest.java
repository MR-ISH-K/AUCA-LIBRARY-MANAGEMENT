package rw.ac.auca.library.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ApplicationContextTest extends IntegrationTestBase {

    @Autowired ApplicationContext context;

    @Test
    @DisplayName("The whole application starts with the isolated test database")
    void contextLoads() {
        assertNotNull(context);
    }
}
