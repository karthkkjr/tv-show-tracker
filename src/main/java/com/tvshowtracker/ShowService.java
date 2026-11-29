package com.tvshowtracker;

import com.google.gson.JsonParseException;
import com.tvshowtracker.model.Show;

import java.io.IOException;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Combines the database and the API.
 * Refreshes tracked shows and sorts them by next air date.
 */
public class ShowService {
    private final ShowDao dao;
    private final TvMazeClient client;

    /** A show plus whether its data was successfully refreshed from TVMaze just now. */
    public record ShowEntry(Show show, boolean refreshed) {}

    public ShowService(ShowDao dao, TvMazeClient client) {
        this.dao = dao;
        this.client = client;
    }

    //Returns the user's shows with up-to-date next-episode dates, soonest first.
    // Shows with no upcoming episode go at the end. 
    // If a show can't be refreshed, its last saved data is used and refreshed is false.
    public List<ShowEntry> getUpcomingShows(int userId) throws SQLException {
        List<ShowEntry> entries = new ArrayList<>();
        for (Show stored : dao.getShowsForUser(userId)) {
            entries.add(refresh(stored));
        }

        Comparator<ShowEntry> byDate = Comparator.comparing(
                (ShowEntry e) -> airInstant(e.show()),
                Comparator.nullsLast(Comparator.<Instant>naturalOrder()));
        entries.sort(byDate.thenComparing(e -> e.show().getTitle()));
        return entries;
    }

    // Fetches fresh data for one show and saves it. If anything fails, keeps the stored copy.
    private ShowEntry refresh(Show stored) {
        try {
            Optional<String> json = client.fetchShowByIdJson(stored.getShowId());
            if (json.isEmpty()) {
                return new ShowEntry(stored, false);
            }
            Show fresh = ShowParser.parseShow(json.get());
            dao.saveShow(fresh);
            return new ShowEntry(fresh, true);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new ShowEntry(stored, false);
        } catch (IOException | SQLException | JsonParseException | IllegalStateException e) {
            return new ShowEntry(stored, false);
        }
    }

    // Converts a show's stored air date to an Instant, or null if it has none. */
    public static Instant airInstant(Show show) {
        String date = show.getNextAirDate();
        if (date == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(date).toInstant(); // e.g. 2026-12-05T02:00:00+00:00
        } catch (DateTimeParseException e) {
            try {
                return LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant();  // e.g. 2026-12-05
            } catch (DateTimeParseException e2) {
                return null;
            }
        }
    }
}
