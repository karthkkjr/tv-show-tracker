package com.tvshowtracker;

import com.tvshowtracker.model.Show;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * All database operations for users and their tracked shows.
 */
public class ShowDao {

    // Returns the user's id, creating the user first if they don't exist.
    public int getOrCreateUser(String username) throws SQLException {
        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT OR IGNORE INTO users (username) VALUES (?)")) {
                insert.setString(1, username);
                insert.executeUpdate();
            }
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT user_id FROM users WHERE username = ?")) {
                select.setString(1, username);
                try (ResultSet resultSet = select.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt("user_id");
                }
            }
        }
    }

    // Inserts the show, or updates its details if it's already saved.
    public void saveShow(Show show) throws SQLException {
        String sql = """
            INSERT INTO shows (show_id, title, status, next_air_date)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(show_id) DO UPDATE SET
                title = excluded.title,
                status = excluded.status,
                next_air_date = excluded.next_air_date
            """;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, show.getShowId());
            ps.setString(2, show.getTitle());
            ps.setString(3, show.getStatus());
            ps.setString(4, show.getNextAirDate()); 
            ps.executeUpdate();
        }
    }

    // Adds a saved show to the user's list. Returns false if they already tracked it.
    public boolean addShowForUser(int userId, int showId) throws SQLException {
        String sql = "INSERT OR IGNORE INTO users_shows (user_id, show_id) VALUES (?, ?)";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, showId);
            return ps.executeUpdate() > 0;
        }
    }

    // Removes a show from the user's list. Returns false if they weren't tracking it.
    public boolean removeShowForUser(int userId, int showId) throws SQLException {
        String sql = "DELETE FROM users_shows WHERE user_id = ? AND show_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, showId);
            return ps.executeUpdate() > 0;
        }
    }

    // Returns every show the user tracks, as last saved.
    public List<Show> getShowsForUser(int userId) throws SQLException {
        String sql = """
            SELECT s.show_id, s.title, s.status, s.next_air_date
            FROM shows s
            JOIN users_shows us ON us.show_id = s.show_id
            WHERE us.user_id = ?
            """;
        List<Show> shows = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet resultSet = ps.executeQuery()) {
                while (resultSet.next()) {
                    shows.add(new Show(
                            resultSet.getInt("show_id"),
                            resultSet.getString("title"),
                            resultSet.getString("status"),
                            resultSet.getString("next_air_date")));
                }
            }
        }
        return shows;
    }
}