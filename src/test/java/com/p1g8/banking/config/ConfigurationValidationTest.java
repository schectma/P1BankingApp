package com.p1g8.banking.config;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Properties;

import org.junit.jupiter.api.Test;

class ConfigurationValidationTest {

    @Test
    void postgresProviderRejectsMissingOrBlankProperties() {
        String[] propertyNames = {"db.url", "db.username", "db.password"};

        for (String propertyName : propertyNames) {
            Properties missingProperty = validProperties();
            missingProperty.remove(propertyName);
            assertThrows(
                IllegalArgumentException.class,
                () -> new PostgresConnectionProvider(missingProperty),
                propertyName);

            Properties blankProperty = validProperties();
            blankProperty.setProperty(propertyName, " ");
            assertThrows(
                IllegalArgumentException.class,
                () -> new PostgresConnectionProvider(blankProperty),
                propertyName);
        }
    }

    @Test
    void mongoConfigRejectsMissingOrBlankProperties() {
        String[] propertyNames = {
            "mongo.connection.uri",
            "mongo.database.name"
        };

        for (String propertyName : propertyNames) {
            Properties missingProperty = validProperties();
            missingProperty.remove(propertyName);
            assertThrows(
                IllegalArgumentException.class,
                () -> new MongoConfig(missingProperty),
                propertyName);

            Properties blankProperty = validProperties();
            blankProperty.setProperty(propertyName, " ");
            assertThrows(
                IllegalArgumentException.class,
                () -> new MongoConfig(blankProperty),
                propertyName);
        }
    }

    private Properties validProperties() {
        Properties properties = new Properties();
        properties.setProperty(
            "db.url",
            "jdbc:postgresql://localhost:5432/banking_app");
        properties.setProperty("db.username", "test-user");
        properties.setProperty("db.password", "test-password");
        properties.setProperty(
            "mongo.connection.uri",
            "mongodb://localhost:27017");
        properties.setProperty("mongo.database.name", "banking_app_test");
        return properties;
    }
}
