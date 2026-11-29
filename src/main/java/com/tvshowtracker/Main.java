package com.tvshowtracker;

import com.tvshowtracker.model.Show;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        DatabaseManager.initialize();

        TvMazeClient client = new TvMazeClient();
        ShowDao dao = new ShowDao();

        int userId = dao.getOrCreateUser("karth");
        System.out.println("User id: " + userId);

        // Fetch two shows, save them, and track them
        for (String name : new String[]{"severance", "breaking bad"}) {
            Show show = ShowParser.parseShow(client.fetchShowJson(name).orElseThrow());
            dao.saveShow(show);
            boolean added = dao.addShowForUser(userId, show.getShowId());
            System.out.println("Added " + show.getTitle() + "? " + added);
        }

        // Adding the same show again should return false
        Show again = ShowParser.parseShow(client.fetchShowJson("severance").orElseThrow());
        System.out.println("Add Severance again? " + dao.addShowForUser(userId, again.getShowId()));

        System.out.println("\nTracked shows:");
        List<Show> shows = dao.getShowsForUser(userId);
        shows.forEach(s -> System.out.println(" - " + s));

        // Remove one
        boolean removed = dao.removeShowForUser(userId, again.getShowId());
        System.out.println("\nRemoved Severance? " + removed);
        System.out.println("Shows left: " + dao.getShowsForUser(userId).size());
    }
}