package com.tvshowtracker;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class Main {
    public static void main(String[] args) throws Exception {
        DatabaseManager.initialize();

        try (Connection connection = DatabaseManager.getConnection();
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")) {
            
            System.out.println("Tables in showtracker.db: ");
            while (resultSet.next()) {
                System.out.println(" - " + resultSet.getString("name"));
            }
        }
    }
}


