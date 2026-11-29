package com.tvshowtracker;

import com.tvshowtracker.model.Show;
import java.util.Optional;

public class Main {
    public static void main(String[] args) throws Exception {
        TvMazeClient client = new TvMazeClient();

        // A show that's likely airing
        Optional<String> json = client.fetchShowJson("the simpsons");
        if (json.isPresent()) {
            Show show = ShowParser.parseShow(json.get());
            System.out.println(show);
            System.out.println("ID: " + show.getShowId());  
        }

        // A show that has ended (should say no upcoming episode)
        Optional<String> ended = client.fetchShowJson("breaking bad");
        if (ended.isPresent()) {
            System.out.println(ShowParser.parseShow(ended.get()));
        }

        // Fake input
        Optional<String> bad = client.fetchShowJson("asdfqwerzxcv");
        System.out.println("Nonsense search found a match? " + bad.isPresent());
    }
}