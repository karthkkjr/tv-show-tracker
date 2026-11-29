package com.tvshowtracker.model;

/**
 * A TV show, matching a row in the 'shows' table.
 * nextAirDate is null when TVMaze has no upcoming episode scheduled. 
 */
public class Show {
    private final int showId;
    private final String title;
    private final String status;
    private final String nextAirDate;

    public Show(int showId, String title, String status, String nextAirDate) {
        this.showId = showId;
        this.title = title;
        this.status = status;
        this.nextAirDate = nextAirDate;
    }

    public int getShowId() {
        return showId;
    }
    
    public String getTitle() {
        return title;
    }

    public String getStatus() {
        return status;
    }

    public String getNextAirDate() {
        return nextAirDate;
    }

    @Override
    public String toString() {
        String next = (nextAirDate == null) ? "No upcoming episode" : nextAirDate;
        return title + " [" + status + "] - next episode: " + next;
    }

}