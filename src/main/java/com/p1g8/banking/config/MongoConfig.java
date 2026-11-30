package com.p1g8.banking.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import java.util.Properties;

public class MongoConfig implements AutoCloseable {

    private final MongoClient mongoClient;
    private final MongoDatabase database;

    public MongoConfig(Properties properties) {

        String connectionUri =
            PropertiesLoader.requireProperty(
                properties,
                "mongo.connection.uri");
        String databaseName =
            PropertiesLoader.requireProperty(
                properties,
                "mongo.database.name");

        mongoClient = MongoClients.create(connectionUri);
        database = mongoClient.getDatabase(databaseName);
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    @Override
    public void close() {
        mongoClient.close();
    }
}