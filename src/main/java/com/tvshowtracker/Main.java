package com.tvshowtracker;

import com.google.gson.Gson;
import java.sql.Connection;
import java.sql.DriverManager;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version"));
        System.out.println("Gson says: " + new Gson().toJson("it works"));
        try (Connection c = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            System.out.println("SQLite connected: " + !c.isClosed());
        }
    }
}


