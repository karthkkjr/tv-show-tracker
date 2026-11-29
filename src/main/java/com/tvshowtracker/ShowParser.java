package com.tvshowtracker;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import com.tvshowtracker.model.Show;


/**
 * Turns the raw JSON from TvMaze into a Show object using Gson.
 */
public class ShowParser {
    
    // Parses one show's JSON (as returned by /singlesearch/shows?embed=nextepisode).
    // Throws JsonParseException if the JSON is malformed or missing required fields
    public static Show parseShow(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();

        if (!root.has("id") || !root.has("name")) {
            throw new JsonParseException("Response is missing 'id' or 'name'");
        }

        int id = root.get("id").getAsInt();
        String title = root.get("name").getAsString();
        String status = getStringOrNull(root, "status");

        // Next episode only exists if one is scheduled
        String nextAirDate = null;

        if (root.has("_embedded") && root.get("_embedded").isJsonObject()) {
            JsonObject embedded = root.getAsJsonObject("_embedded");
            if (embedded.has("nextepisode") 
                && embedded.get("nextepisode").isJsonObject()) {
                JsonObject episode = embedded.getAsJsonObject("nextepisode");
                nextAirDate = getStringOrNull(episode, "airstamp");
                if (nextAirDate == null) {
                    nextAirDate = getStringOrNull(episode, "airdate");
                }
            }
        }

        return new Show(id, title, status, nextAirDate);
    }

    // Reads a string field, returning null if it's missing or JSON null.
    private static String getStringOrNull(JsonObject obj, String key) {
        JsonElement element = obj.get(key);
        return (element == null || element.isJsonNull()) ? null : element.getAsString();
    }
}
