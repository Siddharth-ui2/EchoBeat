package org.example;

public class OnlineTrack {
    private final String id;
    private final String name;
    private final String artist;
    private final String audioUrl;
    private final String artworkUrl;

    public OnlineTrack(
            String id,
            String name,
            String artist,
            String audioUrl,
            String artworkUrl
    ) {
        this.id = id;
        this.name = name;
        this.artist = artist;
        this.audioUrl = audioUrl;
        this.artworkUrl = artworkUrl;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getArtist() {
        return artist;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public String getArtworkUrl() {
        return artworkUrl;
    }
}
