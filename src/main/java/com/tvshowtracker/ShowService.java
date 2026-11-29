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

    public ShowService(ShowDao dao, TvMazeClient client) {
        this.dao = dao;
        this.client = client;
    }

    // Returns user's shows with up-to-date next-episode dates, soonest first.
    // Shows with no upcoming episode go at the end.
    public List<Show> getUpcomingShows(int userId) throws SQLException {
        List<Show> refreshed = new ArrayList<>();
        for (Show stored : dao.getShowsForUser(userId)) {
            refreshed.add(refresh(stored));
        }

        Comparator<Show> byDate = Comparator.comparing(
            ShowService::airInstant, Comparator.nullsLast(Comparator.naturalOrder()));
        refreshed.sort(byDate.thenComparing(Show::getTitle));
        
        return refreshed;
    }

    // Fetches fresh data for one show and saves it.
    // If anything fails, keep the stored copy.
    private Show refresh(Show stored) {
        try {
            Optional<String> json = client.fetchShowByIdJson(stored.getShowId());
            if (json.isEmpty()) {
                return stored;
            }
            Show fresh = ShowParser.parseShow(json.get());
            dao.saveShow(fresh);
            return fresh;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return stored;
        } catch (IOException | SQLException | JsonParseException | IllegalStateException e) {
            return stored;
        }
    }

    // Converts a show's stored air date to an Instant, or null if it has none.
    public static Instant airInstant(Show show) {
        String date = show.getNextAirDate();
        if (date == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(date).toInstant(); // e.g. 2026-12-05T02:00:00+00:00
        } catch (DateTimeParseException e) {
            try {
                return LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant(); // e.g. 2026-12-05
            } catch (DateTimeParseException e2) {
                return null;
            }
        }
    }
}
