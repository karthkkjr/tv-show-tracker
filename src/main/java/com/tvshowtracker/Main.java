package com.tvshowtracker;

import com.google.gson.JsonParseException;
import com.tvshowtracker.model.Show;

import java.io.IOException;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.regex.Pattern;

/**
 * Command-line interface: the main program loop.
 */
public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEE, MMM d, yyyy 'at' h:mm a z");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9 _.-]{1,30}");
    private static final int MAX_SEARCH_LENGTH = 100;

    public static void main(String[] args) {
        try {
            DatabaseManager.initialize();
        } catch (SQLException e) {
            System.out.println("Couldn't open the database (showtracker.db): " + e.getMessage());
            System.out.println("Check that this folder is writable and no other program is using the file.");
            return;
        }

        TvMazeClient client = new TvMazeClient();
        ShowDao dao = new ShowDao();
        ShowService service = new ShowService(dao, client);

        System.out.println("=== TV Show Tracker ===");
        String username = askUsername();

        int userId;
        try {
            userId = dao.getOrCreateUser(username);
        } catch (SQLException e) {
            System.out.println("Couldn't load your account: " + e.getMessage());
            return;
        }
        System.out.println("Welcome, " + username + "!");

        boolean running = true;
        while (running) {
            printMenu();
            String choice = prompt("Choose an option: ");
            try {
                switch (choice) {
                    case "1" -> addShow(client, dao, userId);
                    case "2" -> viewUpcoming(service, userId);
                    case "3" -> removeShow(dao, userId);
                    case "4" -> running = false;
                    default -> System.out.println("Please enter 1, 2, 3, or 4.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Interrupted. Exiting.");
                running = false;
            } catch (IOException e) {
                System.out.println("Couldn't get data from TVmaze. Check your internet connection and try again.");
                System.out.println("(" + e.getMessage() + ")");
            } catch (SQLException e) {
                System.out.println("Database problem: " + e.getMessage());
                System.out.println("Make sure showtracker.db isn't open in another program.");
            } catch (JsonParseException | IllegalStateException e) {
                System.out.println("TVmaze sent a response the app couldn't understand. Try again later.");
            } catch (Exception e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
        }
        System.out.println("Goodbye!");
    }

    private static String askUsername() {
        while (true) {
            String name = prompt("Enter your username (letters, numbers, spaces, _ . -): ");
            if (USERNAME_PATTERN.matcher(name).matches()) {
                return name;
            }
            System.out.println("Usernames must be 1-30 characters using letters, numbers, spaces, _ . or -");
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("1. Search for a show and track it");
        System.out.println("2. View upcoming episodes");
        System.out.println("3. Stop tracking a show");
        System.out.println("4. Quit");
    }

    private static void addShow(TvMazeClient client, ShowDao dao, int userId) throws Exception {
        String name = prompt("Show name: ");
        if (name.isEmpty()) {
            System.out.println("No name entered.");
            return;
        }
        if (name.length() > MAX_SEARCH_LENGTH) {
            System.out.println("That name is too long (max " + MAX_SEARCH_LENGTH + " characters).");
            return;
        }

        Optional<String> json = client.fetchShowJson(name);
        if (json.isEmpty()) {
            System.out.println("No show found matching \"" + name + "\".");
            return;
        }

        Show show = ShowParser.parseShow(json.get());
        System.out.println("Found: " + describe(show));
        String answer = prompt("Track this show? (y/n): ");
        if (!answer.equalsIgnoreCase("y")) {
            System.out.println("Okay, not tracking it.");
            return;
        }

        dao.saveShow(show);
        if (dao.addShowForUser(userId, show.getShowId())) {
            System.out.println("Now tracking " + show.getTitle() + ".");
        } else {
            System.out.println("You're already tracking " + show.getTitle() + ".");
        }
    }

    private static void viewUpcoming(ShowService service, int userId) throws Exception {
        System.out.println("Checking for the latest episode dates...");
        List<ShowService.ShowEntry> entries = service.getUpcomingShows(userId);
        if (entries.isEmpty()) {
            System.out.println("You aren't tracking any shows yet. Choose option 1 to add one.");
            return;
        }

        System.out.println();
        System.out.println("Your shows (soonest episode first):");
        boolean anyStale = false;
        for (int i = 0; i < entries.size(); i++) {
            ShowService.ShowEntry entry = entries.get(i);
            String marker = entry.refreshed() ? "" : " *";
            anyStale |= !entry.refreshed();
            System.out.println((i + 1) + ". " + describe(entry.show()) + marker);
        }
        if (anyStale) {
            System.out.println();
            System.out.println("* Couldn't refresh these from TVmaze, so the last saved dates are shown.");
        }
    }

    private static void removeShow(ShowDao dao, int userId) throws Exception {
        List<Show> shows = dao.getShowsForUser(userId);
        if (shows.isEmpty()) {
            System.out.println("You aren't tracking any shows.");
            return;
        }
        for (int i = 0; i < shows.size(); i++) {
            System.out.println((i + 1) + ". " + shows.get(i).getTitle());
        }

        String input = prompt("Number of the show to remove (or press Enter to cancel): ");
        if (input.isEmpty()) {
            return;
        }
        int number;
        try {
            number = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("That isn't a number.");
            return;
        }
        if (number < 1 || number > shows.size()) {
            System.out.println("Please choose a number from the list.");
            return;
        }

        Show chosen = shows.get(number - 1);
        dao.removeShowForUser(userId, chosen.getShowId());
        System.out.println("Stopped tracking " + chosen.getTitle() + ".");
    }

    // One line of text describing a show and when its next episode airs (in local time). */
    private static String describe(Show show) {
        Instant when = ShowService.airInstant(show);
        String next = (when == null)
                ? "No upcoming episode"
                : DATE_FORMAT.format(when.atZone(ZoneId.systemDefault()));
        String status = (show.getStatus() == null) ? "Unknown" : show.getStatus();
        return show.getTitle() + " [" + status + "] - " + next;
    }

    // Prints a prompt and returns the trimmed line the user types. Exits cleanly if input ends. */
    private static String prompt(String message) {
        System.out.print(message);
        if (!scanner.hasNextLine()) {
            System.out.println();
            System.out.println("Goodbye!");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }
}