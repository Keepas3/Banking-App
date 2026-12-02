package com.bryan.banking.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public class MongoConnection {

    private static MongoClient client;

    private MongoConnection() {}

    public static MongoDatabase getDatabase() {
        Properties config = loadConfig();
        String uri = setting(config, "MONGO_URI", "mongo.uri");
        String databaseName = setting(config, "MONGO_DATABASE", "mongo.database");

        if (client == null) {
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(uri))
                    .applyToClusterSettings(cluster -> cluster.serverSelectionTimeout(5, TimeUnit.SECONDS))
                    .build();
            client = MongoClients.create(settings);
        }
        return client.getDatabase(databaseName);
    }

    public static void close() {
        if (client != null) {
            client.close();
            client = null;
        }
    }

    private static Properties loadConfig() {
        Properties props = new Properties();
        Path file = Path.of("application.properties");
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                System.err.println("Warning: could not read application.properties - " + e.getMessage());
            }
        }
        return props;
    }

    private static String setting(Properties config, String envName, String propKey) {
        String value = System.getenv(envName);
        if (value == null || value.isBlank()) {
            value = config.getProperty(propKey);
        }
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                "Missing config '" + propKey + "'. Add it to application.properties or set env var " + envName);
        }
        return value.trim();
    }
}
