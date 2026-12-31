package org.example;

import java.util.ArrayList;
import java.util.Collections;

public class Playlist {

    private ArrayList<Song> songs;
    private int currentIndex;

    public Playlist() {
        songs = new ArrayList<>();
        currentIndex = 0;
    }

    public void addSong(Song song) {
        songs.add(song);
    }

    public void removeSong(Song song) {
        songs.remove(song);
    }

    public ArrayList<Song> getSongs() {
        return songs;
    }

    public Song getCurrentSong() {

        if (songs.isEmpty())
            return null;

        return songs.get(currentIndex);
    }

    public Song nextSong() {

        if (songs.isEmpty())
            return null;

        currentIndex = (currentIndex + 1) % songs.size();

        return songs.get(currentIndex);
    }

    public Song previousSong() {

        if (songs.isEmpty())
            return null;

        currentIndex--;

        if (currentIndex < 0)
            currentIndex = songs.size() - 1;

        return songs.get(currentIndex);
    }

    public void shuffle() {

        Collections.shuffle(songs);
        currentIndex = 0;
    }

    public int size() {
        return songs.size();
    }
}