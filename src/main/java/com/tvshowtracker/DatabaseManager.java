package com.tvshowtracker;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Opens connections to the local SQLite database and creates the tables
public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:showtracker.db";

    // Opens a new connection
    public static Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(DB_URL);

        // Tells SQLite to ignore foreign keys
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }

        return connection;
    }

    // Creates the tables if they don't exist yet. Safe to call every time the app starts
    public static void initialize() throws SQLException {
        try (Connection connection = getConnection(); 
            Statement statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL
                )
            """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS shows (
                    show_id INTEGER PRIMARY KEY,
                    title TEXT NOT NULL,
                    status TEXT,
                    next_air_date TEXT
                )
            """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS users_shows (
                    user_id INTEGER NOT NULL,
                    show_id INTEGER NOT NULL,
                    PRIMARY KEY (user_id, show_id),
                    FOREIGN KEY (user_id) REFERENCES users(user_id),
                    FOREIGN KEY (show_id) REFERENCES shows(show_id)
                )
            """);
        }
    }
}