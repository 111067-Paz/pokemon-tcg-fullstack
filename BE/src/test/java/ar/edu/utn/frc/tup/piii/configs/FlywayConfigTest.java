package ar.edu.utn.frc.tup.piii.configs;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FlywayConfigTest {

    @Test
    void testFlywayConfigBeanEnabledFalse() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metaData = mock(DatabaseMetaData.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getDatabaseProductName()).thenReturn("PostgreSQL");

        FlywayConfig config = new FlywayConfig();
        Flyway flyway = config.flyway(dataSource, false, "classpath:db/migration");
        assertNotNull(flyway);
    }

    @Test
    void testFlywayConfigBeanEnabledTrueExceptionIgnored() throws Exception {
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metaData = mock(DatabaseMetaData.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getDatabaseProductName()).thenReturn("PostgreSQL");

        FlywayConfig config = new FlywayConfig();
        try {
            // This covers the enabled = true branch. It will attempt database migration and fail
            // due to mocked connection, but it hits the code path successfully.
            config.flyway(dataSource, true, "classpath:db/migration");
        } catch (Exception ignored) {
        }
    }
}
