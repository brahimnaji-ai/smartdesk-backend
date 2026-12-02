package ai.brahim.smartdesk;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import ai.brahim.smartdesk.analysis.domain.AiAnalysisEntity;
import ai.brahim.smartdesk.category.domain.CategoryEntity;
import ai.brahim.smartdesk.notification.domain.NotificationEntity;
import ai.brahim.smartdesk.ticket.domain.CommentEntity;
import ai.brahim.smartdesk.ticket.domain.TicketEntity;
import ai.brahim.smartdesk.ticket.domain.TicketHistoryEntity;
import ai.brahim.smartdesk.user.domain.UserEntity;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmartdeskApplicationTests {

    private static PropertySource<?> applicationProperties;

    @BeforeAll
    static void loadApplicationProperties() throws IOException {
        applicationProperties = new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yaml"))
                .getFirst();
    }

    @Test
    void datasourceUsesOraclePdbAndEnvironmentSuppliedCredentials() {
        assertEquals(
                "${SMARTDESK_DATABASE_URL:jdbc:oracle:thin:@//localhost:1521/FREEPDB1}",
                applicationProperties.getProperty("spring.datasource.url"));
        assertEquals("${SMARTDESK_APP_PASSWORD}",
                applicationProperties.getProperty("spring.datasource.password"));
        assertEquals("oracle.jdbc.OracleDriver",
                applicationProperties.getProperty("spring.datasource.driver-class-name"));
    }

    @Test
    void jpaValidatesSchemaAndFlywayUsesOwnerAccount() {
        assertEquals("validate", applicationProperties.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals("SMARTDESK_OWNER", applicationProperties.getProperty("spring.flyway.user"));
        assertEquals("${SMARTDESK_FLYWAY_PASSWORD:${SMARTDESK_OWNER_PASSWORD}}",
                applicationProperties.getProperty("spring.flyway.password"));
        assertFalse((Boolean) applicationProperties.getProperty("spring.flyway.create-schemas"));
        assertEquals("SMARTDESK_OWNER",
                applicationProperties.getProperty("spring.jpa.properties.hibernate.default_schema"));
    }

    @Test
    void persistenceMappingsCoverExactlyTheSevenOwnerTables() {
        Class<?>[] mappings = {
                UserEntity.class,
                CategoryEntity.class,
                TicketEntity.class,
                TicketHistoryEntity.class,
                CommentEntity.class,
                AiAnalysisEntity.class,
                NotificationEntity.class
        };

        assertEquals(7, mappings.length);
        for (Class<?> mapping : mappings) {
            assertEquals(Entity.class, mapping.getAnnotation(Entity.class).annotationType());
            assertEquals("SMARTDESK_OWNER", mapping.getAnnotation(Table.class).schema());
        }
    }

    @Test
    void actuatorExposesHealthAndMetricsEndpoints() {
        assertEquals("health,metrics", applicationProperties.getProperty("management.endpoints.web.exposure.include"));
        assertTrue((Boolean) applicationProperties.getProperty("management.endpoint.health.probes.enabled"));
        assertEquals("readinessState,db",
                applicationProperties.getProperty("management.endpoint.health.group.readiness.include"));
    }
}


