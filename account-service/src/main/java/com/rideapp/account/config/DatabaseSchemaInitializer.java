package com.rideapp.account.config;

import lombok.extern.slf4j.Slf4j;
import liquibase.integration.spring.SpringLiquibase;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.regex.Pattern;

/**
 * Each service owns one schema in the shared database (this one: app.database.schema = accounts).
 * Liquibase can't create its own schema, so this creates it just before Liquibase runs.
 */
@Slf4j
@Component
public class DatabaseSchemaInitializer implements BeanPostProcessor {

    private static final Pattern SCHEMA_NAME = Pattern.compile("[a-z_][a-z0-9_]{0,62}");

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        if (bean instanceof SpringLiquibase liquibase && liquibase.getDefaultSchema() != null) {
            String schema = liquibase.getDefaultSchema();
            if (!SCHEMA_NAME.matcher(schema).matches()) {
                throw new BeanInitializationException("Invalid schema name: " + schema);
            }
            try (Connection connection = liquibase.getDataSource().getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute("CREATE SCHEMA IF NOT EXISTS " + schema);
            } catch (SQLException e) {
                throw new BeanInitializationException("Could not create schema " + schema, e);
            }
            log.info("Database schema {} ready", schema);
        }
        return bean;
    }
}
