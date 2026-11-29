package com.tvshowtracker;

import com.tvshowtracker.model.Show;

public class Main {
    public static void main(String[] args) throws Exception {
        DatabaseManager.initialize();

        TvMazeClient client = new TvMazeClient();
        ShowDao dao = new ShowDao();
        ShowService service = new ShowService(dao, client);

        int userId = dao.getOrCreateUser("karth");

        // Track a mix of shows (swap in others if these have no upcoming dates)
        String[] names = {"abbott elementary", "survivor", "saturday night live", "breaking bad"};
        for (String name : names) {
            Show show = ShowParser.parseShow(client.fetchShowJson(name).orElseThrow());
            dao.saveShow(show);
            dao.addShowForUser(userId, show.getShowId());
        }

        System.out.println("Upcoming episodes (soonest first):");
        for (Show s : service.getUpcomingShows(userId)) {
            System.out.println(" - " + s);
        }
    }
}