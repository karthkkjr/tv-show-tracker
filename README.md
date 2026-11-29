# tv-show-tracker

A command-line app that lets you search for TV shows, track them in a local database, and see when each show's next episode airs, soonest first.

## The Problem

Trouble keeping track of when your favorite TV shows release the next episode? You are not alone. There are so many places to look online.

## Features

- Search for a show by name using the [TVmaze API](https://www.tvmaze.com/api)
- Track shows per user, stored in a local SQLite database
- View all tracked shows sorted by next episode date (soonest first), shown in your local time zone
- Episode dates are refreshed from TVmaze each time you view your list
- If you're offline, the app falls back to the last saved dates and marks them with `*`
- Handles invalid input, missing shows, network failures, and API rate limiting

## How It Works

You enter a show name in the command-line menu. `TvMazeClient` sends the request to the TVmaze API and gets JSON back. `ShowParser` uses Gson to turn the JSON into a `Show` object. `ShowDao` saves it to a local SQLite database over JDBC. When you view your list, `ShowService` refreshes each tracked show from TVmaze, then sorts them by earliest next-episode date.

```
Main (CLI menu loop)
 ├─ TvMazeClient ──> TVmaze API         (HTTP requests, returns raw JSON)
 │    └─ ShowParser ──> Show            (Gson parsing)
 ├─ ShowService                         (refresh + sort by next air date)
 └─ ShowDao ──> DatabaseManager ──> showtracker.db   (JDBC / SQLite)
```

## Tech Stack

- **Language:** Java 21
- **Build tool:** Maven
- **Libraries:** SQLite JDBC (`org.xerial:sqlite-jdbc`), Gson, Java `HttpClient`
- **External API:** [TVmaze](https://www.tvmaze.com/api)

## Setup

Requirements: Java 21 and Maven.

```
git clone https://github.com/karthkkjr/tv-show-tracker
cd tv-show-tracker
```

## Usage

Run from the project folder:

```
mvn compile exec:java -Dexec.mainClass=com.tvshowtracker.Main
```

Or open the project in your Java IDE (Java 21) and run `Main.java`. If your IDE doesn't accept keyboard input in its output panel, use the terminal command above.

The app asks for a username, then shows a menu:

```
1. Search for a show and track it
2. View upcoming episodes
3. Stop tracking a show
4. Quit
```

Your data is saved in `showtracker.db`, created in the folder you run the app from, so your shows are still there next time you start it with the same username.

## Project Structure

```
src/main/java/com/tvshowtracker/
├── Main.java              CLI menu and program loop
├── TvMazeClient.java      HTTP client for the TVmaze API
├── ShowParser.java        Parses TVmaze JSON into Show objects (Gson)
├── ShowService.java       Refreshes tracked shows and sorts by next air date
├── ShowDao.java           Database operations for users and tracked shows (JDBC)
├── DatabaseManager.java   SQLite connection and table setup
└── model/
    └── Show.java          Show data model
```

## Database

Three tables, created automatically on first run:

- `users`: `user_id`, `username`
- `shows`: `show_id` (TVmaze ID), `title`, `status`, `next_air_date`
- `users_shows`: links users to the shows they track

## Roadmap

- [ ] App with GUI
- [ ] Yearly schedule for individual shows
- [x] Live episode countdown

## Author

Karthikeya Atmakuru

GitHub: [karthkkjr](https://github.com/karthkkjr)

## License

MIT. See [LICENSE](LICENSE).
