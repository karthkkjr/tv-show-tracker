package com.tvshowtracker;

import java.util.Optional;

public class Main {
    public static void main(String[] args) throws Exception {
        TvMazeClient client = new TvMazeClient();

        Optional<String> json = client.fetchShowJson("severance");
        System.out.println(json.orElse("No match found"));

        System.out.println();
        System.out.println("Nonsense search found a match? "
                + client.fetchShowJson("asdfqwerzxcv").isPresent());
    }
}