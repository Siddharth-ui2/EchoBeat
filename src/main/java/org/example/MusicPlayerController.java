package org.example;

import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Base64;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import java.util.Collections;
import java.util.prefs.Preferences;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.jaudiotagger.tag.FieldKey;
import javafx.scene.control.ListView;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;
import javafx.util.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.control.ProgressIndicator;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.images.Artwork;

import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;


import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;

public class MusicPlayerController {

    @FXML private ImageView albumArt;
    @FXML private ImageView miniAlbumArt;
    @FXML private ImageView bottomAlbumArt;

    @FXML private TextField searchField;

    @FXML private Label songName;
    @FXML private Label artistName;
    @FXML private Label currentTime;
    @FXML private Label totalTime;
    @FXML private Label miniSongName;
    @FXML private Label bottomSongName;
    @FXML private Label bottomArtistName;
    @FXML private Button removeFromPlaylistButton;



    @FXML private Slider progressSlider;
    @FXML private Slider volumeSlider;

    @FXML private VBox centerPanel;
    @FXML private StackPane albumCard;
    @FXML private Canvas audioVisualizer;
    @FXML private StackPane visualizerContainer;

    private static final int VISUALIZER_BANDS = 48;
    private static final double VISUALIZER_THRESHOLD = -60.0;

    @FXML private ListView<String> playlistView;
    @FXML private Label emptyStateLabel;
    @FXML private Button favoriteButton;
    @FXML private Button backToPlaylistsButton;
    @FXML private Button playPauseButton;
    @FXML private Button shuffleButton;
    @FXML private Button repeatButton;

    @FXML private Button libraryButton;
    @FXML private Button favoritesNavButton;
    @FXML private Button recentlyPlayedNavButton;
    @FXML private Button playlistsNavButton;
    @FXML private Button exploreNavButton;
    @FXML private Button addToPlaylistButton;

    private boolean showingExplore = false;
    private VBox explorePage;
    private VBox playlistTracksContainer;

    private List<Node> homeContent;
    private VBox playlistsPage;

    private List<Node> contentBeforeNowPlaying;

    private ImageView nowPlayingArt;
    private Label nowPlayingTitle;
    private Label nowPlayingArtist;
    private Label nowPlayingCurrentTime;
    private Label nowPlayingTotalTime;
    private Label nowPlayingFallback;
    private Slider nowPlayingProgressSlider;
    private Button nowPlayingPlayPauseButton;
    private Button nowPlayingFavoriteButton;

    private boolean changingNowPlayingProgress = false;


    private final List<File> songs = new ArrayList<>();
    private final List<File> allSongs = new ArrayList<>();
    private final List<File> filteredSongs = new ArrayList<>();
    private List<File> playbackSongs = new ArrayList<>();

    // Custom playlists
    private final Map<String, List<File>> customPlaylists = new LinkedHashMap<>();

    private String activePlaylistName = null;
    private boolean showingCustomPlaylist = false;

    private final Path playlistsFile = Paths.get(
            System.getProperty("user.home"), ".echobeat", "playlists.txt"
    );
    private final Preferences preferences =
            Preferences.userNodeForPackage(MusicPlayerController.class);

    private boolean showingPlaylists = false;

    private final Set<File> favoriteSongs = new HashSet<>();
    private final Set<String> onlineFavoriteTrackIds = new HashSet<>();

    private final Path onlineFavoritesFile = Paths.get(
            System.getProperty("user.home"),
            ".echobeat",
            "online-favorites.txt"
    );
    private boolean showingFavorites = false;

    private final Random random = new Random();

    private MediaPlayer mediaPlayer;
    private Timeline progressTimeline;

    private final List<OnlineTrack> onlinePlaybackTracks = new ArrayList<>();
    private int currentOnlineIndex = -1;
    private boolean playingOnline = false;

    private int currentIndex = -1;

    private final List<File> recentlyPlayedSongs = new ArrayList<>();

    private final Path recentlyPlayedFile = Paths.get(
            System.getProperty("user.home"), ".echobeat", "recently-played.txt"
    );

    private boolean showingRecentlyPlayed = false;

    private final Path favoritesFile = Paths.get(
            System.getProperty("user.home"), ".echobeat", "favorites.txt"
    );

    private boolean changingProgress = false;
    private boolean updatingPlaylist = false;
    private boolean shuffleEnabled = false;
    private boolean repeatEnabled = false;

    @FXML
    public void initialize() {
        // Load saved favorites
        loadFavorites();
        loadOnlineFavorites();
        loadRecentlyPlayed();
        loadCustomPlaylists();
        // Restore playback preferences
        shuffleEnabled = preferences.getBoolean("shuffleEnabled", false);
        repeatEnabled = preferences.getBoolean("repeatEnabled", false);

        if (volumeSlider != null) {
            volumeSlider.setValue(
                    preferences.getDouble("volume", 0.7)
            );
        }

        updateToggleButton(shuffleButton, shuffleEnabled);
        updateToggleButton(repeatButton, repeatEnabled);

        // Search listener
        if (searchField != null) {
            searchField.textProperty().addListener((obs, oldText, newText) -> {
                filterSongs(newText);
            });
        }

        // Volume listener
        // Volume listener
        if (volumeSlider != null) {
            volumeSlider.valueProperty().addListener((obs, oldValue, newValue) -> {

                double volume = newValue.doubleValue();

                if (mediaPlayer != null) {
                    mediaPlayer.setVolume(volume);
                }

                preferences.putDouble("volume", volume);
            });
        }

        // Playlist selection listener
        if (playlistView != null) {
            playlistView.getSelectionModel().selectedIndexProperty().addListener((obs, oldIndex, newIndex) -> {
                if (updatingPlaylist || newIndex == null || newIndex.intValue() < 0) return;

                int index = newIndex.intValue();
                if (index >= filteredSongs.size()) return;

                File selectedSong = filteredSongs.get(index);
                playbackSongs = new ArrayList<>(filteredSongs);
                playTrack(playbackSongs.indexOf(selectedSong));
            });
        }
        if (centerPanel != null) {
            homeContent = new ArrayList<>(centerPanel.getChildren());
        }
        if (progressSlider != null) {
            progressSlider.setMin(0);
            progressSlider.setMax(100);
            progressSlider.setValue(0);

            progressSlider.setOnMousePressed(event -> {
                changingProgress = true;
            });

            progressSlider.setOnMouseReleased(event -> {
                seekToSliderPosition();
                changingProgress = false;
            });
        }

// Responsive album art
        setupResponsiveAlbumArt();

        // UI tooltips
        setupTooltips();

        // Hide visualizer until music starts playing
        if (visualizerContainer != null) {
            visualizerContainer.setVisible(false);
            visualizerContainer.setManaged(false);
        }
        // Disable song actions until a track is loaded
        if (favoriteButton != null) {
            favoriteButton.setDisable(true);
        }

        if (removeFromPlaylistButton != null) {
            removeFromPlaylistButton.setDisable(true);
        }
        if (addToPlaylistButton != null) {
            addToPlaylistButton.setDisable(true);
        }
    }
    // Choose a local music folder.
    @FXML
    private void openFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose Your Music Folder");

        Window window = null;

        if (playlistView != null
                && playlistView.getScene() != null) {
            window = playlistView.getScene().getWindow();
        }

        File folder = chooser.showDialog(window);

        if (folder == null) {
            return;
        }

        // Reset to Library when opening a new folder
        showingFavorites = false;
        showingRecentlyPlayed = false;
        showingCustomPlaylist = false;
        activePlaylistName = null;

        updateNavigationButtons();

        disposePlayer();

        songs.clear();
        allSongs.clear();
        filteredSongs.clear();

        currentIndex = -1;

        if (favoriteButton != null) {
            favoriteButton.setDisable(true);
            favoriteButton.setText("♡");
        }

        if (removeFromPlaylistButton != null) {
            removeFromPlaylistButton.setDisable(true);
        }

        if (addToPlaylistButton != null) {
            addToPlaylistButton.setDisable(true);
        }

        File[] files = folder.listFiles(
                file -> file.isFile() && isSupportedAudio(file)
        );

        if (files != null) {
            Arrays.sort(
                    files,
                    (a, b) -> a.getName()
                            .compareToIgnoreCase(b.getName())
            );

            songs.addAll(Arrays.asList(files));
        }

        allSongs.addAll(songs);

        filterSongs(
                searchField == null ? "" : searchField.getText()
        );

        if (songs.isEmpty()) {
            updateSongLabels(
                    "No audio files found",
                    "Choose another folder"
            );

            updateAlbumArt(null);

            if (playlistView != null) {
                playlistView.getSelectionModel().clearSelection();
            }

            return;
        }

        if (!playbackSongs.isEmpty()) {
            playTrack(0);
            selectVisibleSong(playbackSongs.get(0));
        }
    }

    private boolean isSupportedAudio(File file) {
        String name = file.getName().toLowerCase();

        return name.endsWith(".mp3")
                || name.endsWith(".wav")
                || name.endsWith(".aiff")
                || name.endsWith(".aif")
                || name.endsWith(".m4a");
    }

    // Search filters the visible playlist, not the source song collection.
    private void filterSongs(String query) {
        if (playlistView == null) return;

        File currentlyPlaying = null;

        if (currentIndex >= 0 && currentIndex < playbackSongs.size()) {
            currentlyPlaying = playbackSongs.get(currentIndex);
        }

        String search = query == null ? "" : query.trim().toLowerCase();

        // Update the empty queue message based on the current view.
        if (emptyStateLabel != null) {

            String message;

            if (!search.isEmpty()) {
                message = "No songs found for \"" + query.trim() + "\"";

            } else if (showingFavorites) {
                message = "No favourites yet. Tap ♡ on a song to save it.";

            } else if (showingRecentlyPlayed) {
                message = "Nothing played recently. Start listening!";

            } else if (showingCustomPlaylist) {
                message = "♫\nThis playlist is empty\nAdd songs using the + button to get started.";

            } else {
                message = "No songs here. Open a folder to add music.";
            }

            emptyStateLabel.setText(message);
        }

        filteredSongs.clear();

        List<File> sourceSongs;

        if (showingCustomPlaylist && activePlaylistName != null) {
            sourceSongs = customPlaylists.getOrDefault(
                    activePlaylistName, new ArrayList<>()
            );
        } else if (showingRecentlyPlayed) {
            sourceSongs = recentlyPlayedSongs;
        } else if (showingFavorites) {
            sourceSongs = allSongs.stream()
                    .filter(favoriteSongs::contains)
                    .collect(Collectors.toList());
        } else {
            sourceSongs = allSongs;
        }
        for (File song : sourceSongs) {
            if (displayName(song).toLowerCase().contains(search)) {
                filteredSongs.add(song);
            }
        }

        playbackSongs = new ArrayList<>(filteredSongs);

        if (currentlyPlaying != null && playbackSongs.contains(currentlyPlaying)) {
            currentIndex = playbackSongs.indexOf(currentlyPlaying);
        } else {
            currentIndex = -1;
        }

        updatingPlaylist = true;

        try {
            playlistView.getSelectionModel().clearSelection();

            playlistView.getItems().setAll(
                    filteredSongs.stream()
                            .map(this::displayName)
                            .collect(Collectors.toList())
            );

            if (currentlyPlaying != null) {
                selectVisibleSong(currentlyPlaying);
            }
        } finally {
            updatingPlaylist = false;
        }
    }

    private String displayName(File file) {
        String name = file.getName();

        int dot = name.lastIndexOf('.');

        return dot > 0
                ? name.substring(0, dot)
                : name;
    }

    // Load and play the original song at the supplied index.
    private void playTrack(int index) {
        playingOnline = false;
        currentOnlineIndex = -1;
        if (index < 0 || index >= playbackSongs.size()) {
            return;
        }

        disposePlayer();
        currentIndex = index;
        File file = playbackSongs.get(index);

        updateQueueHighlight(file);

        addToRecentlyPlayed(file);

        updateFavoriteButton();
        if (favoriteButton != null) {
            favoriteButton.setDisable(false);
        }
        if (removeFromPlaylistButton != null) {
            removeFromPlaylistButton.setDisable(false);
        }

        if (addToPlaylistButton != null) {
            addToPlaylistButton.setDisable(false);
        }
        updateSongLabels(displayName(file), "Local audio");
        updateAlbumArt(file);

        if (currentTime != null) {
            currentTime.setText("00:00");
        }

        if (totalTime != null) {
            totalTime.setText("00:00");
        }

        if (progressSlider != null) {
            progressSlider.setMin(0);
            progressSlider.setMax(100);
            progressSlider.setValue(0);
        }

        updatePlayPauseButton(false);

        try {
            Media media = new Media(file.toURI().toString());
            MediaPlayer newPlayer = new MediaPlayer(media);
            mediaPlayer = newPlayer;

            setupAudioVisualizer(newPlayer);

            newPlayer.setOnReady(() -> {
                if (mediaPlayer != newPlayer) {
                    return;
                }

                Duration duration = newPlayer.getTotalDuration();

                if (progressSlider != null) {
                    progressSlider.setMin(0);
                    progressSlider.setMax(100);
                    progressSlider.setValue(0);
                }

                if (totalTime != null) {
                    totalTime.setText(formatTime(duration));
                }

                newPlayer.setVolume(
                        volumeSlider != null ? volumeSlider.getValue() : 0.7
                );

                newPlayer.play();
                updatePlayPauseButton(true);
            });

            newPlayer.setOnError(() -> {

                // Ignore errors from an old player.
                if (mediaPlayer != newPlayer) {
                    return;
                }

                String errorMessage = newPlayer.getError() != null
                        ? newPlayer.getError().getMessage()
                        : "An unknown playback error occurred.";

                updatePlayPauseButton(false);

                System.err.println(
                        "Playback error for " + file.getName()
                                + ": " + errorMessage
                );

                ButtonType skipButton = new ButtonType("Skip to next");

                Alert alert = new Alert(
                        Alert.AlertType.ERROR,
                        "EchoBeat couldn't play \"" + displayName(file)
                                + "\".\n\n" + errorMessage,
                        skipButton,
                        ButtonType.OK
                );

                alert.setTitle("Playback Error");
                alert.setHeaderText("Unable to play this track");

                alert.showAndWait().ifPresent(response -> {
                    if (response == skipButton) {
                        nextSong();
                    }
                });
            });
            newPlayer.setOnEndOfMedia(this::handleTrackEnd);
            startProgressUpdates();

        } catch (Exception ex) {
            updatePlayPauseButton(false);
            System.err.println("Could not play " + file.getName());
            ex.printStackTrace();
        }
    }

    private void playOnlineTrack(int index) {

        if (index < 0 || index >= onlinePlaybackTracks.size()) {
            return;
        }

        disposePlayer();

        playingOnline = true;
        currentOnlineIndex = index;

        // Clear local queue highlight while online music is playing.
        if (playlistView != null) {
            updatingPlaylist = true;
            try {
                playlistView.getSelectionModel().clearSelection();
            } finally {
                updatingPlaylist = false;
            }
        }

        OnlineTrack track = onlinePlaybackTracks.get(index);

        updateSongLabels(track.getName(), track.getArtist());

        // Load online artwork into all three player artwork views.
        Image artwork = null;

        if (track.getArtworkUrl() != null &&
                !track.getArtworkUrl().isBlank()) {
            artwork = new Image(track.getArtworkUrl(), true);
        }

        setArtwork(albumArt, artwork);
        setArtwork(miniAlbumArt, artwork);
        setArtwork(bottomAlbumArt, artwork);

        if (favoriteButton != null) {
            favoriteButton.setDisable(false);
            updateFavoriteButton();
        }
        if (removeFromPlaylistButton != null) {
            removeFromPlaylistButton.setDisable(false);
        }

        if (addToPlaylistButton != null) {
            addToPlaylistButton.setDisable(false);
        }

        if (currentTime != null) {
            currentTime.setText("00:00");
        }

        if (totalTime != null) {
            totalTime.setText("00:00");
        }

        if (progressSlider != null) {
            progressSlider.setMin(0);
            progressSlider.setMax(100);
            progressSlider.setValue(0);
        }

        try {
            Media media = new Media(track.getAudioUrl());
            MediaPlayer newPlayer = new MediaPlayer(media);

            mediaPlayer = newPlayer;

            setupAudioVisualizer(newPlayer);

            newPlayer.setOnReady(() -> {

                if (mediaPlayer != newPlayer) return;

                Duration duration = newPlayer.getTotalDuration();

                if (totalTime != null) {
                    totalTime.setText(formatTime(duration));
                }

                if (progressSlider != null) {
                    progressSlider.setValue(0);
                }

                newPlayer.setVolume(
                        volumeSlider != null ? volumeSlider.getValue() : 0.7
                );

                newPlayer.play();
                updatePlayPauseButton(true);
            });

            newPlayer.setOnError(() -> {

                if (mediaPlayer != newPlayer) return;

                updatePlayPauseButton(false);

                String errorMessage = newPlayer.getError() != null
                        ? newPlayer.getError().getMessage()
                        : "An unknown playback error occurred.";

                System.err.println("Online playback error: " + errorMessage);

                ButtonType skipButton = new ButtonType("Skip to next");

                Alert alert = new Alert(
                        Alert.AlertType.ERROR,
                        "EchoBeat couldn't stream \"" + track.getName()
                                + "\".\n\n" + errorMessage,
                        skipButton,
                        ButtonType.OK
                );

                alert.setTitle("Streaming Error");
                alert.setHeaderText("Unable to play this online track");

                styleEchoBeatDialog(alert);

                alert.showAndWait().ifPresent(response -> {
                    if (response == skipButton) {
                        handleTrackEnd();
                    }
                });
            });

            newPlayer.setOnEndOfMedia(this::handleTrackEnd);

            startProgressUpdates();

        } catch (Exception ex) {

            updatePlayPauseButton(false);

            String errorMessage = ex.getMessage() != null
                    ? ex.getMessage()
                    : "An unknown error occurred.";

            System.err.println("Could not start online playback: " + errorMessage);

            Alert alert = new Alert(
                    Alert.AlertType.ERROR,
                    "EchoBeat couldn't start \"" + track.getName()
                            + "\".\n\n" + errorMessage,
                    ButtonType.OK
            );

            alert.setTitle("Playback Error");
            alert.setHeaderText("Unable to start this track");

            styleEchoBeatDialog(alert);
            alert.showAndWait();
        }
    }

    @FXML
    private void toggleFavorite() {

        if (playingOnline) {
            if (currentOnlineIndex < 0 ||
                    currentOnlineIndex >= onlinePlaybackTracks.size()) {
                return;
            }

            OnlineTrack track = onlinePlaybackTracks.get(currentOnlineIndex);
            String trackId = track.getId();

            if (onlineFavoriteTrackIds.contains(trackId)) {
                onlineFavoriteTrackIds.remove(trackId);
            } else {
                onlineFavoriteTrackIds.add(trackId);
            }

            saveOnlineFavorites();
            updateFavoriteButton();

            showToast(
                    onlineFavoriteTrackIds.contains(trackId)
                            ? "♥ Added to Favorites"
                            : "♡ Removed from Favorites"
            );
            return;
        }

        if (currentIndex < 0 || currentIndex >= playbackSongs.size()) {
            return;
        }

        File currentSong = playbackSongs.get(currentIndex);

        if (favoriteSongs.contains(currentSong)) {
            favoriteSongs.remove(currentSong);
        } else {
            favoriteSongs.add(currentSong);
        }

        updateFavoriteButton();
        showToast(
                favoriteSongs.contains(currentSong)
                        ? "♥ Added to Favorites"
                        : "♡ Removed from Favorites"
        );
        saveFavorites();
        filterSongs(searchField == null ? "" : searchField.getText());
    }
    private void updateFavoriteButton() {

        if (favoriteButton == null) {
            return;
        }

        // Online track
        if (playingOnline
                && currentOnlineIndex >= 0
                && currentOnlineIndex < onlinePlaybackTracks.size()) {

            OnlineTrack track = onlinePlaybackTracks.get(currentOnlineIndex);

            boolean isFavorite =
                    onlineFavoriteTrackIds.contains(track.getId());

            favoriteButton.setText(isFavorite ? "♥" : "♡");

            favoriteButton.setAccessibleText(
                    isFavorite ? "Remove from favorites" : "Add to favorites"
            );

            return;
        }

        // Local track
        if (currentIndex < 0 || currentIndex >= playbackSongs.size()) {
            favoriteButton.setText("♡");
            favoriteButton.setAccessibleText("Add to favorites");
            return;
        }

        File currentSong = playbackSongs.get(currentIndex);

        boolean isFavorite = favoriteSongs.contains(currentSong);

        favoriteButton.setText(isFavorite ? "♥" : "♡");

        favoriteButton.setAccessibleText(
                isFavorite ? "Remove from favorites" : "Add to favorites"
        );
    }
    private void loadOnlineFavorites() {
        try {
            if (Files.exists(onlineFavoritesFile)) {
                onlineFavoriteTrackIds.clear();

                onlineFavoriteTrackIds.addAll(
                        Files.readAllLines(onlineFavoritesFile)
                );
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveOnlineFavorites() {
        try {
            Files.createDirectories(onlineFavoritesFile.getParent());

            Files.write(
                    onlineFavoritesFile,
                    onlineFavoriteTrackIds
            );

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Repeat the current track or move to the next track.
    private void handleTrackEnd() {
        if (mediaPlayer == null) {
            return;
        }

        if (repeatEnabled) {
            mediaPlayer.seek(Duration.ZERO);
            mediaPlayer.play();
            updatePlayPauseButton(true);
        } else {
            nextSong();
        }
    }

    // Read embedded album art from audio metadata.
    private void updateAlbumArt(File file) {
        Image artworkImage = null;

        if (file != null) {
            try {
                AudioFile audioFile = AudioFileIO.read(file);
                Tag tag = audioFile.getTag();

                if (tag != null) {
                    Artwork artwork = tag.getFirstArtwork();

                    if (artwork != null) {
                        byte[] imageBytes = artwork.getBinaryData();

                        if (imageBytes != null
                                && imageBytes.length > 0) {

                            artworkImage = new Image(
                                    new ByteArrayInputStream(imageBytes)
                            );

                            if (artworkImage.isError()) {
                                artworkImage = null;
                            }
                        }
                    }
                }

            } catch (Exception ex) {
                System.out.println(
                        "No embedded artwork for " + file.getName()
                );
            }
        }

        setArtwork(albumArt, artworkImage);
        setArtwork(miniAlbumArt, artworkImage);
        setArtwork(bottomAlbumArt, artworkImage);
    }

    private void setArtwork(ImageView view, Image image) {
        if (view != null) {
            view.setImage(image);
        }

        if (nowPlayingArt != null) {
            nowPlayingArt.setImage(image);
            nowPlayingArt.setVisible(image != null);
        }

        if (nowPlayingFallback != null) {
            nowPlayingFallback.setVisible(image == null);
        }
    }
    private void startProgressUpdates() {
        if (progressTimeline != null) {
            progressTimeline.stop();
        }

        progressTimeline = new Timeline(
                new KeyFrame(Duration.millis(250), event -> {
                    if (mediaPlayer == null) {
                        return;
                    }

                    Duration current = mediaPlayer.getCurrentTime();
                    Duration total = mediaPlayer.getTotalDuration();

                    if (currentTime != null) {
                        currentTime.setText(formatTime(current));
                    }

                    if (totalTime != null) {
                        totalTime.setText(formatTime(total));
                    }

                    if (nowPlayingCurrentTime != null) {
                        nowPlayingCurrentTime.setText(formatTime(current));
                    }

                    if (nowPlayingTotalTime != null) {
                        nowPlayingTotalTime.setText(formatTime(total));
                    }

                    if (nowPlayingProgressSlider != null
                            && !changingNowPlayingProgress
                            && !nowPlayingProgressSlider.isValueChanging()
                            && isValidDuration(total)) {

                        double percentage =
                                current.toMillis() / total.toMillis() * 100.0;

                        nowPlayingProgressSlider.setValue(percentage);
                    }

                    if (progressSlider != null
                            && !changingProgress
                            && !progressSlider.isValueChanging()
                            && isValidDuration(total)) {

                        changingProgress = true;
                        try {
                            double percentage =
                                    current.toMillis() / total.toMillis() * 100.0;

                            progressSlider.setValue(percentage);
                        } finally {
                            changingProgress = false;
                        }
                    }

                    if (mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
                        updatePlayPauseButton(true);
                    } else if (mediaPlayer.getStatus() == MediaPlayer.Status.PAUSED
                            || mediaPlayer.getStatus() == MediaPlayer.Status.STOPPED) {
                        updatePlayPauseButton(false);
                    }
                })
        );

        progressTimeline.setCycleCount(Animation.INDEFINITE);
        progressTimeline.play();
    }

    private void seekToSliderPosition() {
        if (mediaPlayer == null || progressSlider == null) {
            return;
        }

        Duration total = mediaPlayer.getTotalDuration();

        if (isValidDuration(total)) {
            double percentage = progressSlider.getValue() / 100.0;

            mediaPlayer.seek(
                    Duration.millis(total.toMillis() * percentage)
            );
        }
    }
    private boolean isValidDuration(Duration duration) {
        return duration != null
                && !duration.isUnknown()
                && !duration.isIndefinite()
                && duration.toMillis() > 0;
    }

    private String formatTime(Duration duration) {
        if (!isValidDuration(duration)) {
            return "00:00";
        }

        long seconds = Math.max(
                0,
                (long) duration.toSeconds()
        );

        return String.format(
                "%02d:%02d",
                seconds / 60,
                seconds % 60
        );
    }

    private void updateSongLabels(String title, String artist) {
        if (songName != null) {
            songName.setText(title);
        }

        if (artistName != null) {
            artistName.setText(artist);
        }

        if (miniSongName != null) {
            miniSongName.setText(title);
        }

        if (bottomSongName != null) {
            bottomSongName.setText(title);
        }

        if (bottomArtistName != null) {
            bottomArtistName.setText(artist);
        }
        if (nowPlayingTitle != null) {
            nowPlayingTitle.setText(title);
        }

        if (nowPlayingArtist != null) {
            nowPlayingArtist.setText(artist);
        }
    }

    // One main button toggles between play and pause.
    @FXML
    private void togglePlayPause() {
        if (mediaPlayer == null) {
            if (!songs.isEmpty()) {
                playTrack(currentIndex >= 0 ? currentIndex : 0);
            } else {
                openFolder();
            }

            return;
        }

        if (mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            pauseSong();
        } else {
            playSong();
        }
    }

    @FXML
    private void playSong() {
        if (mediaPlayer != null) {
            if (mediaPlayer.getStatus() == MediaPlayer.Status.STOPPED) {
                mediaPlayer.seek(Duration.ZERO);
            }

            mediaPlayer.play();
            updatePlayPauseButton(true);

        }  else if (!playbackSongs.isEmpty()) {
        playTrack(currentIndex >= 0 && currentIndex < playbackSongs.size()
                ? currentIndex : 0);

        } else {
            openFolder();
        }
    }

    @FXML
    private void pauseSong() {
        if (mediaPlayer != null) {
            mediaPlayer.pause();
            updatePlayPauseButton(false);
        }
    }

    @FXML
    private void stopSong() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();

            if (progressSlider != null) {
                progressSlider.setValue(0);
            }

            if (currentTime != null) {
                currentTime.setText("00:00");
            }

            updatePlayPauseButton(false);
        }
    }

    @FXML
    private void nextSong() {
        if (playingOnline) {
            if (onlinePlaybackTracks.isEmpty()) return;

            int next;

            if (shuffleEnabled && onlinePlaybackTracks.size() > 1) {
                do {
                    next = random.nextInt(onlinePlaybackTracks.size());
                } while (next == currentOnlineIndex);
            } else {
                next = (currentOnlineIndex + 1) % onlinePlaybackTracks.size();
            }

            playOnlineTrack(next);
            return;
        }
        if (playbackSongs.isEmpty()) {
            return;
        }

        int next;

        if (shuffleEnabled && playbackSongs.size() > 1) {
            do {
                next = random.nextInt(playbackSongs.size());
            } while (next == currentIndex);
        } else {
            next = (currentIndex + 1) % playbackSongs.size();
        }

        selectAndPlay(next);
    }

    @FXML
    private void previousSong() {
        if (playingOnline) {
            if (onlinePlaybackTracks.isEmpty()) return;

            if (mediaPlayer != null &&
                    mediaPlayer.getCurrentTime().toSeconds() > 3) {
                mediaPlayer.seek(Duration.ZERO);
                return;
            }

            int previous =
                    (currentOnlineIndex - 1 + onlinePlaybackTracks.size())
                            % onlinePlaybackTracks.size();

            playOnlineTrack(previous);
            return;
        }
        if (playbackSongs.isEmpty()) {
            return;
        }

        if (mediaPlayer != null
                && mediaPlayer.getCurrentTime().toSeconds() > 3) {
            mediaPlayer.seek(Duration.ZERO);
            return;
        }

        int previous =
                (currentIndex - 1 + playbackSongs.size()) % playbackSongs.size();

        selectAndPlay(previous);
    }

    @FXML
    private void toggleShuffle() {
        shuffleEnabled = !shuffleEnabled;

        updateToggleButton(shuffleButton, shuffleEnabled);

        if (shuffleButton != null) {
            shuffleButton.setTooltip(
                    new javafx.scene.control.Tooltip(
                            shuffleEnabled ? "Shuffle on" : "Shuffle off"
                    )
            );
        }
        preferences.putBoolean("shuffleEnabled", shuffleEnabled);
    }

    @FXML
    private void toggleRepeat() {
        repeatEnabled = !repeatEnabled;

        updateToggleButton(repeatButton, repeatEnabled);

        if (repeatButton != null) {
            repeatButton.setTooltip(
                    new javafx.scene.control.Tooltip(
                            repeatEnabled
                                    ? "Repeat current track on"
                                    : "Repeat current track off"
                    )
            );
        }
        preferences.putBoolean("repeatEnabled", repeatEnabled);
    }

    private void setupProgressSlider() {
        progressSlider.setOnMousePressed(event -> {
            changingProgress = true;
        });

        progressSlider.setOnMouseReleased(event -> {
            if (mediaPlayer != null) {
                mediaPlayer.seek(
                        Duration.seconds(progressSlider.getValue())
                );
            }

            changingProgress = false;
        });
    }

    private void updatePlayPauseButton(boolean playing) {
        if (playPauseButton != null) {
            playPauseButton.setText(playing ? "Ⅱ" : "▶");

            String buttonDescription = playing ? "Pause" : "Play";

            playPauseButton.setTooltip(
                    new javafx.scene.control.Tooltip(buttonDescription)
            );

            playPauseButton.setAccessibleText(buttonDescription);

            updateToggleButton(playPauseButton, playing);
        }


        if (visualizerContainer != null) {
            visualizerContainer.setVisible(playing);
            visualizerContainer.setManaged(playing);
        }
        if (!playing) {
            clearVisualizer();
        }
        updateNowPlayingPlayButton(playing);
    }

    private void updateToggleButton(Button button, boolean active) {
        if (button == null) {
            return;
        }

        if (active) {
            if (!button.getStyleClass().contains("control-active")) {
                button.getStyleClass().add("control-active");
            }
        } else {
            button.getStyleClass().remove("control-active");
        }
    }

    private void selectAndPlay(int index) {
        if (index < 0 || index >= playbackSongs.size()) return;
        playTrack(index);
    }

    private void selectVisibleSong(File song) {
        if (playlistView == null) {
            return;
        }

        int visibleIndex = filteredSongs.indexOf(song);

        playlistView.getSelectionModel().clearSelection();

        if (visibleIndex >= 0) {
            playlistView.getSelectionModel().select(visibleIndex);
            playlistView.scrollTo(visibleIndex);
        }
    }


    private void disposePlayer() {

        if (progressTimeline != null) {
            progressTimeline.stop();
            progressTimeline = null;
        }

        if (mediaPlayer != null) {

            MediaPlayer oldPlayer = mediaPlayer;

            // Detach callbacks from the old player.
            oldPlayer.setOnEndOfMedia(null);
            oldPlayer.setOnError(null);
            oldPlayer.setAudioSpectrumListener(null);

            oldPlayer.stop();
            oldPlayer.dispose();

            mediaPlayer = null;
        }

        // Clear old visualizer bars.
        if (audioVisualizer != null) {
            GraphicsContext gc = audioVisualizer.getGraphicsContext2D();
            gc.clearRect(
                    0,
                    0,
                    audioVisualizer.getWidth(),
                    audioVisualizer.getHeight()
            );
        }

        updatePlayPauseButton(false);
    }


    private void setupResponsiveAlbumArt() {
        if (centerPanel == null || albumCard == null || albumArt == null) {
            return;
        }

        Runnable resizeAlbum = () -> {
            double availableWidth = centerPanel.getWidth() - 44;
            double availableHeight = centerPanel.getHeight() - 260;

            if (availableWidth <= 0 || availableHeight <= 0) {
                return;
            }

            double size = Math.max(
                    175,
                    Math.min(280, Math.min(
                            availableWidth * 0.72,
                            availableHeight * 0.78
                    ))
            );

            albumCard.setPrefWidth(size);
            albumCard.setPrefHeight(size);

            albumArt.setFitWidth(size * 0.86);
            albumArt.setFitHeight(size * 0.86);
        };

        centerPanel.widthProperty().addListener(
                (obs, oldValue, newValue) -> resizeAlbum.run()
        );

        centerPanel.heightProperty().addListener(
                (obs, oldValue, newValue) -> resizeAlbum.run()
        );

        resizeAlbum.run();
    }

    @FXML
    private void showLibrary() {
        clearNowPlayingState();
        showingExplore = false;
        if (backToPlaylistsButton != null) {
            backToPlaylistsButton.setVisible(false);
            backToPlaylistsButton.setManaged(false);
        }
        restoreHomeContent();
        showingFavorites = false;
        showingRecentlyPlayed = false;
        showingCustomPlaylist = false;
        activePlaylistName = null;

        updateNavigationButtons();
        filterSongs(searchField == null ? "" : searchField.getText());
    }
    @FXML
    private void showFavorites() {
        clearNowPlayingState();
        showingExplore = false;
        if (backToPlaylistsButton != null) {
            backToPlaylistsButton.setVisible(false);
            backToPlaylistsButton.setManaged(false);
        }
        restoreHomeContent();
        showingFavorites = true;
        showingRecentlyPlayed = false;
        showingCustomPlaylist = false;
        activePlaylistName = null;

        updateNavigationButtons();
        filterSongs(searchField == null ? "" : searchField.getText());
    }

    @FXML
    private void showRecentlyPlayed() {
        clearNowPlayingState();
        showingExplore = false;
        if (backToPlaylistsButton != null) {
            backToPlaylistsButton.setVisible(false);
            backToPlaylistsButton.setManaged(false);
        }
        restoreHomeContent();
        showingFavorites = false;
        showingRecentlyPlayed = true;
        showingCustomPlaylist = false;
        activePlaylistName = null;

        updateNavigationButtons();
        filterSongs(searchField == null ? "" : searchField.getText());
    }

    private void updateNavigationButtons() {
        if (libraryButton != null) {
            libraryButton.getStyleClass().remove("nav-button-active");
            if (!showingFavorites && !showingRecentlyPlayed && !showingExplore) {
                libraryButton.getStyleClass().add("nav-button-active");
            }
        }

        if (favoritesNavButton != null) {
            favoritesNavButton.getStyleClass().remove("nav-button-active");
            if (showingFavorites) {
                favoritesNavButton.getStyleClass().add("nav-button-active");
            }
        }

        if (recentlyPlayedNavButton != null) {
            recentlyPlayedNavButton.getStyleClass().remove("nav-button-active");
            if (showingRecentlyPlayed) {
                recentlyPlayedNavButton.getStyleClass().add("nav-button-active");
            }
        }
        if (exploreNavButton != null) {
            exploreNavButton.getStyleClass().remove("nav-button-active");

            if (showingExplore) {
                exploreNavButton.getStyleClass().add("nav-button-active");
            }
        }
    }
    private void loadFavorites() {
        try {
            if (Files.exists(favoritesFile)) {
                favoriteSongs.clear();

                for (String path : Files.readAllLines(favoritesFile)) {
                    File song = new File(path);
                    if (song.exists()) {
                        favoriteSongs.add(song);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveFavorites() {
        try {
            Files.createDirectories(favoritesFile.getParent());

            List<String> paths = favoriteSongs.stream()
                    .map(File::getAbsolutePath)
                    .collect(Collectors.toList());

            Files.write(favoritesFile, paths);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadCustomPlaylists() {
        try {
            customPlaylists.clear();

            if (!Files.exists(playlistsFile)) return;

            for (String line : Files.readAllLines(playlistsFile)) {
                String[] parts = line.split("\\|", 2);

                if (parts.length != 2) continue;

                String name = new String(
                        Base64.getDecoder().decode(parts[0]),
                        java.nio.charset.StandardCharsets.UTF_8
                );

                List<File> playlist = customPlaylists.computeIfAbsent(
                        name, key -> new ArrayList<>()
                );

                if (!parts[1].isEmpty()) {
                    String path = new String(
                            Base64.getDecoder().decode(parts[1]),
                            java.nio.charset.StandardCharsets.UTF_8
                    );

                    File song = new File(path);

                    if (song.exists() && !playlist.contains(song)) {
                        playlist.add(song);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void saveCustomPlaylists() {
        try {
            Files.createDirectories(playlistsFile.getParent());

            List<String> lines = new ArrayList<>();

            for (Map.Entry<String, List<File>> entry : customPlaylists.entrySet()) {
                String encodedName = Base64.getEncoder().encodeToString(
                        entry.getKey().getBytes(java.nio.charset.StandardCharsets.UTF_8)
                );

                if (entry.getValue().isEmpty()) {
                    lines.add(encodedName + "|");
                } else {
                    for (File song : entry.getValue()) {
                        String encodedPath = Base64.getEncoder().encodeToString(
                                song.getAbsolutePath().getBytes(
                                        java.nio.charset.StandardCharsets.UTF_8
                                )
                        );

                        lines.add(encodedName + "|" + encodedPath);
                    }
                }
            }

            Files.write(playlistsFile, lines);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadRecentlyPlayed() {
        try {
            if (Files.exists(recentlyPlayedFile)) {
                recentlyPlayedSongs.clear();

                for (String path : Files.readAllLines(recentlyPlayedFile)) {
                    File song = new File(path);

                    if (song.exists() && !recentlyPlayedSongs.contains(song)) {
                        recentlyPlayedSongs.add(song);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveRecentlyPlayed() {
        try {
            Files.createDirectories(recentlyPlayedFile.getParent());

            List<String> paths = recentlyPlayedSongs.stream()
                    .map(File::getAbsolutePath)
                    .collect(Collectors.toList());

            Files.write(recentlyPlayedFile, paths);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void addToRecentlyPlayed(File song) {
        recentlyPlayedSongs.remove(song);
        recentlyPlayedSongs.add(0, song);

        // Keep the latest 50 tracks.
        if (recentlyPlayedSongs.size() > 50) {
            recentlyPlayedSongs.remove(recentlyPlayedSongs.size() - 1);
        }

        saveRecentlyPlayed();
    }

    @FXML
    private void createPlaylist() {

        javafx.scene.control.Dialog<String> dialog =
                new javafx.scene.control.Dialog<>();

        dialog.setTitle("Create Playlist");

        if (centerPanel != null && centerPanel.getScene() != null) {
            dialog.initOwner(centerPanel.getScene().getWindow());
        }

        javafx.scene.control.DialogPane pane = dialog.getDialogPane();

        Label icon = new Label("♫");
        icon.getStyleClass().add("playlist-dialog-icon");

        Label heading = new Label("Create your playlist");
        heading.getStyleClass().add("playlist-dialog-title");

        Label subtitle = new Label(
                "Give your next collection a name."
        );
        subtitle.getStyleClass().add("playlist-dialog-subtitle");

        TextField nameField = new TextField();
        nameField.setPromptText("Enter playlist name...");
        nameField.getStyleClass().add("playlist-name-field");
        nameField.setMaxWidth(Double.MAX_VALUE);

        VBox content = new VBox(
                12, icon, heading, subtitle, nameField
        );
        content.getStyleClass().add("playlist-dialog-content");

        pane.setHeader(null);
        pane.setGraphic(null);
        pane.setContent(content);

        ButtonType createButton = new ButtonType(
                "Create Playlist",
                javafx.scene.control.ButtonBar.ButtonData.OK_DONE
        );

        pane.getButtonTypes().addAll(
                createButton,
                ButtonType.CANCEL
        );

        styleEchoBeatDialog(dialog);

        dialog.setResultConverter(button ->
                button == createButton ? nameField.getText() : null
        );

        dialog.showAndWait().ifPresent(name -> {

            String playlistName = name.trim();

            if (playlistName.isEmpty()) return;

            if (customPlaylists.containsKey(playlistName)) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Playlist Exists");
                alert.setHeaderText("That name is already taken");
                alert.setContentText(
                        "Try choosing a different playlist name."
                );
                styleEchoBeatDialog(alert);
                alert.showAndWait();
                return;
            }

            customPlaylists.put(playlistName, new ArrayList<>());
            saveCustomPlaylists();
            showToast("♫ Playlist created: " + playlistName);

            if (centerPanel != null && playlistsPage != null) {
                showPlaylists();
            }

            activePlaylistName = playlistName;
            showingCustomPlaylist = true;
            showingFavorites = false;
            showingRecentlyPlayed = false;

            updateNavigationButtons();
            filterSongs(searchField == null ? "" : searchField.getText());
        });
    }


    @FXML
    private void showPlaylists() {
        clearNowPlayingState();
        showingFavorites = false;
        showingRecentlyPlayed = false;
        showingCustomPlaylist = false;
        activePlaylistName = null;

        updateNavigationButtons();

        if (centerPanel == null) return;

        playlistsPage = new VBox(22);
        playlistsPage.setFillWidth(true);
        playlistsPage.setStyle("-fx-padding: 12 8 12 8;");

        // Header
        Label heading = new Label("Your Playlists");
        heading.setStyle(
                "-fx-font-size: 28px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #fff4fb;"
        );

        Label subtitle = new Label(
                customPlaylists.size() + " playlists in your collection"
        );
        subtitle.setStyle(
                "-fx-font-size: 13px;" +
                        "-fx-text-fill: #aaa6c9;"
        );

        Button createButton = new Button("+ Create Playlist");
        createButton.setStyle(
                "-fx-background-color: linear-gradient(to right, #e9a9d5, #a9b5ff);" +
                        "-fx-text-fill: #211b35;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 20;" +
                        "-fx-padding: 10 18 10 18;" +
                        "-fx-cursor: hand;"
        );
        createButton.setOnAction(event -> createPlaylist());

        HBox header = new HBox(15, heading, createButton);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        // Playlist grid
        GridPane grid = new GridPane();
        grid.setHgap(22);
        grid.setVgap(22);
        grid.setPadding(new javafx.geometry.Insets(10, 0, 10, 10));

        int index = 0;

        for (Map.Entry<String, List<File>> entry : customPlaylists.entrySet()) {

            String name = entry.getKey();
            int songCount = entry.getValue().size();

            // Card
            VBox card = new VBox(12);
            card.setPrefSize(230, 275);
            card.setMinSize(210, 260);
            card.setMaxWidth(250);
            card.setPadding(new javafx.geometry.Insets(16));
            card.getStyleClass().add("playlist-card");



            // Artwork container
            StackPane coverFrame = new StackPane();
            coverFrame.setPrefSize(190, 125);
            coverFrame.setMinHeight(125);
            coverFrame.setMaxWidth(Double.MAX_VALUE);

            coverFrame.setStyle(
                    "-fx-background-color: linear-gradient(to bottom right, #59466f, #343d68, #356b7b);" +
                            "-fx-background-radius: 12;"
            );

            ImageView cover = new ImageView();
            cover.setFitWidth(190);
            cover.setFitHeight(125);
            cover.setPreserveRatio(false);
            cover.setSmooth(true);

            Label placeholder = new Label("♫");
            placeholder.setStyle(
                    "-fx-font-size: 42px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: #f0b7dc;"
            );

            // Load first song's embedded artwork
            if (!entry.getValue().isEmpty()) {
                File firstSong = entry.getValue().get(0);

                try {
                    AudioFile audioFile = AudioFileIO.read(firstSong);
                    Tag tag = audioFile.getTag();

                    if (tag != null) {
                        Artwork artwork = tag.getFirstArtwork();

                        if (artwork != null && artwork.getBinaryData() != null) {
                            Image image = new Image(
                                    new ByteArrayInputStream(artwork.getBinaryData())
                            );

                            if (!image.isError()) {
                                cover.setImage(image);
                            }
                        }
                    }
                } catch (Exception e) {
                    System.out.println("Could not load playlist artwork.");
                }
            }

            placeholder.setVisible(cover.getImage() == null);
            cover.setVisible(cover.getImage() != null);

            coverFrame.getChildren().addAll(cover, placeholder);

            // Playlist name
            Label playlistName = new Label(name);
            playlistName.setWrapText(true);
            playlistName.setStyle(
                    "-fx-font-size: 17px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: #fff2fb;"
            );

            // Song count
            Label count = new Label(songCount + " songs");
            count.setStyle(
                    "-fx-font-size: 12px;" +
                            "-fx-text-fill: #aaa6c9;"
            );

            // Open button
            Button openButton = new Button("Open Playlist");
            openButton.setMaxWidth(Double.MAX_VALUE);
            openButton.setStyle(
                    "-fx-background-color: linear-gradient(to right, #efaed2, #bcbaff);" +
                            "-fx-text-fill: #24203d;" +
                            "-fx-font-weight: bold;" +
                            "-fx-background-radius: 10;" +
                            "-fx-padding: 9 14 9 14;" +
                            "-fx-cursor: hand;"
            );
            openButton.setOnAction(event -> openCustomPlaylist(name));

            // Rename and delete
            Button renameButton = new Button("Rename");
            Button deleteButton = new Button("Delete");

            String managementStyle =
                    "-fx-background-color: #39314f;" +
                            "-fx-text-fill: #e3d9f5;" +
                            "-fx-background-radius: 8;" +
                            "-fx-cursor: hand;";

            renameButton.setStyle(managementStyle);
            deleteButton.setStyle(managementStyle);

            renameButton.setOnAction(event -> renamePlaylist(name));
            deleteButton.setOnAction(event -> deletePlaylist(name));

            HBox managementButtons = new HBox(
                    8, renameButton, deleteButton
            );
            managementButtons.setAlignment(
                    javafx.geometry.Pos.CENTER_LEFT
            );

            card.getChildren().addAll(
                    coverFrame,
                    playlistName,
                    count,
                    openButton,
                    managementButtons
            );

            int column = index % 3;
            int row = index / 3;

            grid.add(card, column, row);

            index++;
        }

        // Empty state
        if (customPlaylists.isEmpty()) {
            Label emptyMessage = new Label(
                    "No playlists yet. Create your first playlist!"
            );

            emptyMessage.setStyle(
                    "-fx-font-size: 15px;" +
                            "-fx-text-fill: #aaa6c9;" +
                            "-fx-padding: 25 5 25 5;"
            );

            playlistsPage.getChildren().addAll(
                    header, subtitle, emptyMessage
            );
        } else {
            playlistsPage.getChildren().addAll(
                    header, subtitle, grid
            );
        }

        VBox.setVgrow(grid, Priority.ALWAYS);

        centerPanel.getChildren().setAll(playlistsPage);
    }

    @FXML
    private void addCurrentSongToPlaylist() {

        if (currentIndex < 0 || currentIndex >= playbackSongs.size()) {
            return;
        }

        if (customPlaylists.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("No Playlists");
            alert.setHeaderText("Your collection is empty");
            alert.setContentText("Create a playlist first!");
            styleEchoBeatDialog(alert);
            alert.showAndWait();
            return;
        }

        File currentSong = playbackSongs.get(currentIndex);

        // Custom playlist selection dialog
        javafx.scene.control.Dialog<String> dialog =
                new javafx.scene.control.Dialog<>();

        dialog.setTitle("Add to Playlist");

        if (centerPanel != null && centerPanel.getScene() != null) {
            dialog.initOwner(centerPanel.getScene().getWindow());
        }

        javafx.scene.control.DialogPane pane = dialog.getDialogPane();

        javafx.scene.control.Label icon = new javafx.scene.control.Label("♫");
        icon.getStyleClass().add("playlist-dialog-icon");

        Label heading = new Label("Add to your collection");
        heading.getStyleClass().add("playlist-dialog-title");

        Label subtitle = new Label(
                "Choose where you want to save \"" +
                        displayName(currentSong) + "\""
        );
        subtitle.getStyleClass().add("playlist-dialog-subtitle");
        subtitle.setWrapText(true);

        javafx.scene.control.ComboBox<String> picker =
                new javafx.scene.control.ComboBox<>();

        picker.getItems().setAll(customPlaylists.keySet());
        picker.getSelectionModel().selectFirst();
        picker.setMaxWidth(Double.MAX_VALUE);
        picker.getStyleClass().add("playlist-dialog-combo");

        VBox content = new VBox(12, icon, heading, subtitle, picker);
        content.getStyleClass().add("playlist-dialog-content");

        pane.setHeader(null);
        pane.setGraphic(null);
        pane.setContent(content);

        ButtonType addButton = new ButtonType(
                "Add to playlist",
                javafx.scene.control.ButtonBar.ButtonData.OK_DONE
        );

        pane.getButtonTypes().addAll(addButton, ButtonType.CANCEL);

        styleEchoBeatDialog(dialog);

        dialog.setResultConverter(button ->
                button == addButton ? picker.getValue() : null
        );

        dialog.showAndWait().ifPresent(name -> {

            List<File> playlist = customPlaylists.get(name);

            if (playlist == null) return;

            if (playlist.contains(currentSong)) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Already Added");
                alert.setHeaderText("This song is already in your playlist");
                alert.setContentText(displayName(currentSong));
                styleEchoBeatDialog(alert);
                alert.showAndWait();
                return;
            }

            playlist.add(currentSong);
            saveCustomPlaylists();

            if (showingCustomPlaylist && name.equals(activePlaylistName)) {
                filterSongs(searchField == null ? "" : searchField.getText());
            }

            showToast("♫ Added to " + name);

        });
    }


    private void openCustomPlaylist(String name) {
        clearNowPlayingState();
        if (!customPlaylists.containsKey(name)) return;

        activePlaylistName = name;

        showingCustomPlaylist = true;
        showingFavorites = false;
        showingRecentlyPlayed = false;
        showingExplore = false;

        if (backToPlaylistsButton != null) {
            backToPlaylistsButton.setVisible(false);
            backToPlaylistsButton.setManaged(false);
        }

        updateNavigationButtons();

        if (searchField != null) {
            searchField.clear();
        }

        filterSongs("");

        buildCustomPlaylistPage(name);
    }
    private void restoreHomeContent() {
        if (centerPanel != null && homeContent != null) {
            centerPanel.getChildren().setAll(homeContent);
        }


    }

    private void renamePlaylist(String oldName) {

        javafx.scene.control.Dialog<String> dialog =
                new javafx.scene.control.Dialog<>();

        dialog.setTitle("Rename Playlist");

        if (centerPanel != null && centerPanel.getScene() != null) {
            dialog.initOwner(centerPanel.getScene().getWindow());
        }

        javafx.scene.control.DialogPane pane = dialog.getDialogPane();

        Label icon = new Label("♫");
        icon.getStyleClass().add("playlist-dialog-icon");

        Label heading = new Label("Rename your playlist");
        heading.getStyleClass().add("playlist-dialog-title");

        Label subtitle = new Label(
                "Give \"" + oldName + "\" a fresh identity."
        );
        subtitle.getStyleClass().add("playlist-dialog-subtitle");

        TextField nameField = new TextField(oldName);
        nameField.getStyleClass().add("playlist-name-field");
        nameField.setMaxWidth(Double.MAX_VALUE);
        nameField.selectAll();

        VBox content = new VBox(
                12, icon, heading, subtitle, nameField
        );
        content.getStyleClass().add("playlist-dialog-content");

        pane.setHeader(null);
        pane.setGraphic(null);
        pane.setContent(content);

        ButtonType renameButton = new ButtonType(
                "Save Changes",
                javafx.scene.control.ButtonBar.ButtonData.OK_DONE
        );

        pane.getButtonTypes().addAll(
                renameButton,
                ButtonType.CANCEL
        );

        styleEchoBeatDialog(dialog);

        dialog.setResultConverter(button ->
                button == renameButton ? nameField.getText() : null
        );

        dialog.showAndWait().ifPresent(input -> {

            String newName = input.trim();

            if (newName.isEmpty() || newName.equals(oldName)) {
                return;
            }

            if (customPlaylists.containsKey(newName)) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Playlist Exists");
                alert.setHeaderText("That name is already taken");
                alert.setContentText(
                        "Try choosing a different playlist name."
                );
                styleEchoBeatDialog(alert);
                alert.showAndWait();
                return;
            }

            Map<String, List<File>> updated = new LinkedHashMap<>();

            for (Map.Entry<String, List<File>> entry : customPlaylists.entrySet()) {
                if (entry.getKey().equals(oldName)) {
                    updated.put(newName, entry.getValue());
                } else {
                    updated.put(entry.getKey(), entry.getValue());
                }
            }

            customPlaylists.clear();
            customPlaylists.putAll(updated);

            if (oldName.equals(activePlaylistName)) {
                activePlaylistName = newName;
            }

            saveCustomPlaylists();
            showPlaylists();
        });
    }



    private void deletePlaylist(String name) {

        javafx.scene.control.Dialog<Boolean> dialog =
                new javafx.scene.control.Dialog<>();

        dialog.setTitle("Delete Playlist");

        if (centerPanel != null && centerPanel.getScene() != null) {
            dialog.initOwner(centerPanel.getScene().getWindow());
        }

        javafx.scene.control.DialogPane pane = dialog.getDialogPane();

        Label icon = new Label("!");
        icon.getStyleClass().add("playlist-dialog-icon");

        Label heading = new Label("Delete this playlist?");
        heading.getStyleClass().add("playlist-dialog-title");

        Label playlistName = new Label(name);
        playlistName.getStyleClass().add("playlist-dialog-title");
        playlistName.setWrapText(true);

        Label description = new Label(
                "This will permanently remove this playlist from EchoBeat.\n" +
                        "Your original music files will remain untouched."
        );
        description.getStyleClass().add("playlist-dialog-subtitle");
        description.setWrapText(true);

        VBox content = new VBox(
                12, icon, heading, playlistName, description
        );
        content.getStyleClass().add("playlist-dialog-content");

        pane.setHeader(null);
        pane.setGraphic(null);
        pane.setContent(content);

        ButtonType deleteButton = new ButtonType(
                "Delete Playlist",
                javafx.scene.control.ButtonBar.ButtonData.OK_DONE
        );

        pane.getButtonTypes().addAll(
                ButtonType.CANCEL,
                deleteButton
        );

        styleEchoBeatDialog(dialog);

        dialog.setResultConverter(button ->
                button == deleteButton
        );

        dialog.showAndWait().ifPresent(confirmed -> {

            if (!confirmed) return;

            customPlaylists.remove(name);

            if (name.equals(activePlaylistName)) {
                activePlaylistName = null;
                showingCustomPlaylist = false;
                restoreHomeContent();
                filterSongs(searchField == null ? "" : searchField.getText());
            }

            saveCustomPlaylists();
            showPlaylists();
        });
    }


    @FXML
    private void removeSongFromPlaylist() {

        if (!showingCustomPlaylist || activePlaylistName == null) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setContentText("Open a custom playlist first.");
            alert.showAndWait();
            return;
        }

        if (currentIndex < 0 || currentIndex >= playbackSongs.size()) {
            return;
        }

        File currentSong = playbackSongs.get(currentIndex);

        List<File> playlist = customPlaylists.get(activePlaylistName);

        if (playlist == null || !playlist.contains(currentSong)) {
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Remove Song");
        confirm.setHeaderText("Remove " + displayName(currentSong) + "?");
        confirm.setContentText("This only removes the song from this playlist.");

        confirm.showAndWait().ifPresent(response -> {
            if (response != ButtonType.OK) return;

            playlist.remove(currentSong);

            saveCustomPlaylists();

            filterSongs(searchField == null ? "" : searchField.getText());
        });
    }

    @FXML
    private void backToPlaylists() {
        showingCustomPlaylist = false;
        activePlaylistName = null;

        if (backToPlaylistsButton != null) {
            backToPlaylistsButton.setVisible(false);
            backToPlaylistsButton.setManaged(false);
        }

        showPlaylists();
    }
    private void buildCustomPlaylistPage(String name) {

        List<File> tracks = customPlaylists.get(name);

        if (tracks == null) return;

        VBox page = new VBox(24);
        page.getStyleClass().add("playlist-detail-page");

        // Back navigation
        Button backButton = new Button("←  Back to Playlists");
        backButton.getStyleClass().add("nav-button");
        backButton.setOnAction(e -> showPlaylists());

        // Playlist header
        HBox header = new HBox(24);
        header.setAlignment(Pos.CENTER_LEFT);


        StackPane artwork = new StackPane();
        artwork.setMinSize(180, 180);
        artwork.setPrefSize(180, 180);
        artwork.setMaxSize(180, 180);
        artwork.getStyleClass().add("playlist-detail-artwork");

// Fallback artwork
        Label musicIcon = new Label("♫");
        musicIcon.setStyle("-fx-font-size: 64px;");
        musicIcon.setVisible(true);

// Album artwork image
        ImageView cover = new ImageView();
        cover.setFitWidth(180);
        cover.setFitHeight(180);
        cover.setPreserveRatio(false);
        cover.setSmooth(true);

// Rounded image corners
        javafx.scene.shape.Rectangle clip =
                new javafx.scene.shape.Rectangle(180, 180);
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        cover.setClip(clip);

// Read artwork from the first playlist track
        Image artworkImage = null;

        if (!tracks.isEmpty()) {
            try {
                AudioFile audioFile = AudioFileIO.read(tracks.get(0));
                Tag tag = audioFile.getTag();

                if (tag != null) {
                    Artwork embeddedArtwork = tag.getFirstArtwork();

                    if (embeddedArtwork != null) {
                        byte[] imageBytes = embeddedArtwork.getBinaryData();

                        if (imageBytes != null && imageBytes.length > 0) {
                            Image image = new Image(
                                    new ByteArrayInputStream(imageBytes)
                            );

                            if (!image.isError()) {
                                artworkImage = image;
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                System.out.println("Could not load playlist detail artwork.");
            }
        }

        cover.setImage(artworkImage);
        cover.setVisible(artworkImage != null);
        musicIcon.setVisible(artworkImage == null);

        artwork.getChildren().addAll(cover, musicIcon);


        VBox details = new VBox(10);
        details.setAlignment(Pos.CENTER_LEFT);

        Label type = new Label("PLAYLIST");
        type.getStyleClass().add("section-label");

        Label title = new Label(name);
        title.getStyleClass().add("playlist-detail-title");
        title.setWrapText(true);

        Label count = new Label(
                tracks.size() + (tracks.size() == 1 ? " song" : " songs")
        );
        count.getStyleClass().add("playlist-detail-subtitle");

        HBox actions = new HBox(12);

        Button playAll = new Button("▶  Play All");
        playAll.getStyleClass().add("primary-button");
        playAll.setOnAction(e -> {
            if (!tracks.isEmpty()) {
                playTrack(playbackSongs.indexOf(tracks.get(0)));
            }
        });

        Button shuffle = new Button("⤨  Shuffle");
        shuffle.getStyleClass().add("secondary-button");
        shuffle.setOnAction(e -> {
            if (!tracks.isEmpty()) {
                playbackSongs = new ArrayList<>(tracks);
                Collections.shuffle(playbackSongs);
                playTrack(0);;
            }
        });

        actions.getChildren().addAll(playAll, shuffle);

        details.getChildren().addAll(type, title, count, actions);
        header.getChildren().addAll(artwork, details);

        // Track list
        Label tracksHeading = new Label("Your Tracks");
        tracksHeading.getStyleClass().add("section-title");

        playlistTracksContainer = new VBox(6);


        for (File track : tracks) {

            String artistName = "Unknown Artist";
            String durationText = "--:--";
            Image trackArtwork = null;

            // Read artist, duration and artwork from audio metadata
            try {
                AudioFile audioFile = AudioFileIO.read(track);
                Tag tag = audioFile.getTag();

                if (tag != null) {
                    String artist = tag.getFirst(FieldKey.ARTIST);

                    if (artist != null && !artist.isBlank()) {
                        artistName = artist;
                    }

                    Artwork embeddedArtwork = tag.getFirstArtwork();

                    if (embeddedArtwork != null) {
                        byte[] imageBytes = embeddedArtwork.getBinaryData();

                        if (imageBytes != null && imageBytes.length > 0) {
                            Image image = new Image(
                                    new ByteArrayInputStream(imageBytes)
                            );

                            if (!image.isError()) {
                                trackArtwork = image;
                            }
                        }
                    }
                }

                long seconds = audioFile.getAudioHeader().getTrackLength();

                if (seconds >= 0) {
                    durationText = String.format(
                            "%02d:%02d",
                            seconds / 60,
                            seconds % 60
                    );
                }

            } catch (Exception ex) {
                System.out.println(
                        "Could not read metadata for " + track.getName()
                );
            }

            // Track row
            HBox row = new HBox(14);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("playlist-track-row");

            // Thumbnail
            StackPane thumbnail = new StackPane();
            thumbnail.setMinSize(44, 44);
            thumbnail.setPrefSize(44, 44);
            thumbnail.setMaxSize(44, 44);

            ImageView thumbnailImage = new ImageView(trackArtwork);
            thumbnailImage.setFitWidth(44);
            thumbnailImage.setFitHeight(44);
            thumbnailImage.setPreserveRatio(false);
            thumbnailImage.setSmooth(true);

            Label placeholder = new Label("♫");
            placeholder.setStyle(
                    "-fx-font-size: 20px;" +
                            "-fx-text-fill: #c5baff;"
            );

            thumbnail.getChildren().addAll(thumbnailImage, placeholder);

            thumbnailImage.setVisible(trackArtwork != null);
            placeholder.setVisible(trackArtwork == null);

            // Track title and artist
            VBox trackInfo = new VBox(4);
            trackInfo.setAlignment(Pos.CENTER_LEFT);

            Label trackName = new Label(displayName(track));
            trackName.getStyleClass().add("playlist-track-name");

            Label artist = new Label(artistName);
            artist.getStyleClass().add("playlist-track-artist");

            trackInfo.getChildren().addAll(trackName, artist);

            // Flexible spacing
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            // Duration
            Label duration = new Label(durationText);
            duration.getStyleClass().add("playlist-track-duration");

            // Play icon
            Label playIcon = new Label("▶");
            playIcon.getStyleClass().add("playlist-track-play");

            row.getChildren().addAll(
                    thumbnail,
                    trackInfo,
                    spacer,
                    duration,
                    playIcon
            );

            row.setOnMouseClicked(e ->
                    playTrack(playbackSongs.indexOf(track))
            );

            playlistTracksContainer.getChildren().add(row);
        }


        if (tracks.isEmpty()) {
            Label empty = new Label("This playlist is waiting for some music.");
            empty.getStyleClass().add("empty-state-text");
            playlistTracksContainer.getChildren().add(empty);
        }

        page.getChildren().addAll(
                backButton,
                header,
                tracksHeading,
                playlistTracksContainer
        );

        if (centerPanel != null) {
            centerPanel.getChildren().setAll(page);
        }
    }

    private void styleEchoBeatDialog(javafx.scene.control.Dialog<?> dialog) {
        javafx.scene.control.DialogPane pane = dialog.getDialogPane();

        if (!pane.getStyleClass().contains("echobeat-dialog")) {
            pane.getStyleClass().add("echobeat-dialog");
        }

        if (centerPanel != null && centerPanel.getScene() != null) {

            javafx.scene.Scene scene = centerPanel.getScene();

            // Copy stylesheets attached directly to the Scene.
            pane.getStylesheets().addAll(scene.getStylesheets());

            // Also copy stylesheets attached to the root FXML node.
            if (scene.getRoot() instanceof javafx.scene.Parent root) {
                pane.getStylesheets().addAll(root.getStylesheets());
            }
        }
    }
    private void setupAudioVisualizer(MediaPlayer player) {

        if (audioVisualizer == null) {
            return;
        }

        player.setAudioSpectrumNumBands(VISUALIZER_BANDS);
        player.setAudioSpectrumInterval(0.05);
        player.setAudioSpectrumThreshold((int) VISUALIZER_THRESHOLD);

        player.setAudioSpectrumListener(
                (timestamp, duration, magnitudes, phases) -> {

                    // Ignore callbacks from previous tracks.
                    if (mediaPlayer != player) {
                        return;
                    }

                    if (player.getStatus() != MediaPlayer.Status.PLAYING) {
                        return;
                    }

                    drawVisualizer(magnitudes);
                }
        );
    }



    private void drawVisualizer(float[] magnitudes) {

        if (audioVisualizer == null) {
            return;
        }

        GraphicsContext gc = audioVisualizer.getGraphicsContext2D();

        double width = audioVisualizer.getWidth();
        double height = audioVisualizer.getHeight();

        gc.clearRect(0, 0, width, height);

        double gap = 3;
        double barWidth = (width - gap * (magnitudes.length - 1))
                / magnitudes.length;

        for (int i = 0; i < magnitudes.length; i++) {

            // Boost quieter frequencies so more bars become visible.
            double normalized = (
                    magnitudes[i] - VISUALIZER_THRESHOLD
            ) / -VISUALIZER_THRESHOLD;

            normalized = Math.max(0, Math.min(1, normalized));

            // Compress the range to make quieter bands more responsive.
            normalized = Math.pow(normalized, 0.38);

            // Give every bar a small minimum height.
            double barHeight = 5 + normalized * (height - 10);

            double x = i * (barWidth + gap);
            double y = height - barHeight;

            // Lavender-to-pink gradient effect.
            double hue = 270 + (i / (double) magnitudes.length) * 55;

            gc.setFill(Color.hsb(hue, 0.48, 0.98));

            gc.fillRoundRect(
                    x,
                    y,
                    barWidth,
                    barHeight,
                    5,
                    5
            );
        }
    }



    private void clearVisualizer() {

        if (audioVisualizer == null) {
            return;
        }

        GraphicsContext gc = audioVisualizer.getGraphicsContext2D();

        gc.clearRect(
                0,
                0,
                audioVisualizer.getWidth(),
                audioVisualizer.getHeight()
        );
    }
    @FXML
    private void showExplore() {
        clearNowPlayingState();

        if (backToPlaylistsButton != null) {
            backToPlaylistsButton.setVisible(false);
            backToPlaylistsButton.setManaged(false);
        }

        showingFavorites = false;
        showingRecentlyPlayed = false;
        showingCustomPlaylist = false;
        showingExplore = true;
        activePlaylistName = null;

        updateNavigationButtons();

        if (explorePage == null) {
            buildExplorePage();
        }

        centerPanel.getChildren().setAll(explorePage);
    }

    private void buildExplorePage() {

        explorePage = new VBox(22);
        explorePage.setPadding(new Insets(25));
        explorePage.setFillWidth(true);

        Label heading = new Label("Explore Music");
        heading.setStyle("-fx-font-size: 27px; -fx-font-weight: bold;");

        Label subtitle = new Label(
                "Discover independent music from Jamendo."
        );
        subtitle.setStyle("-fx-text-fill: #aaa4c2; -fx-font-size: 13px;");

        TextField onlineSearchField = new TextField();
        onlineSearchField.setPromptText("Search artists, songs, genres...");
        onlineSearchField.setPrefHeight(42);
        onlineSearchField.setStyle(
                "-fx-background-color: #302947;" +
                        "-fx-text-fill: white;" +
                        "-fx-prompt-text-fill: #aaa4c2;" +
                        "-fx-background-radius: 10;"
        );

        Button searchButton = new Button("Search");
        searchButton.setPrefHeight(42);
        searchButton.setStyle(
                "-fx-background-color: #766394;" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 10;" +
                        "-fx-font-weight: bold;"
        );

        HBox searchBar = new HBox(12, onlineSearchField, searchButton);
        searchBar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(onlineSearchField, Priority.ALWAYS);

        Label statusLabel = new Label("Search for something you love.");
        statusLabel.setStyle("-fx-text-fill: #aaa4c2;");

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        loadingIndicator.setPrefSize(24, 24);
        loadingIndicator.setMaxSize(24, 24);

        Label loadingText = new Label("Finding music for you...");
        loadingText.setStyle("-fx-text-fill: #c9b9e8;");

        HBox loadingState = new HBox(12, loadingIndicator, loadingText);
        loadingState.setAlignment(Pos.CENTER_LEFT);
        loadingState.setVisible(false);
        loadingState.setManaged(false);

        VBox resultsContainer = new VBox(12);

        ScrollPane scrollPane = new ScrollPane(resultsContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle(
                "-fx-background: transparent;" +
                        "-fx-background-color: transparent;"
        );
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        Runnable searchAction = () -> {

            if (searchButton.isDisabled()) {
                return;
            }

            String query = onlineSearchField.getText().trim();

            if (query.isEmpty()) {
                statusLabel.setText("Enter a song, artist or genre.");
                return;
            }

            resultsContainer.getChildren().clear();
            statusLabel.setText("Searching Jamendo...");

            loadingState.setVisible(true);
            loadingState.setManaged(true);

            searchButton.setDisable(true);
            searchButton.setText("Searching...");

            try {
                JamendoService service = new JamendoService();

                service.searchOnlineTracks(query)
                        .thenAccept(tracks -> Platform.runLater(() -> {

                            resultsContainer.getChildren().clear();

                            onlinePlaybackTracks.clear();
                            onlinePlaybackTracks.addAll(tracks);
                            currentOnlineIndex = -1;

                            loadingState.setVisible(false);
                            loadingState.setManaged(false);

                            if (tracks.isEmpty()) {

                                statusLabel.setText("No tracks found.");

                                Label emptyIcon = new Label("♫");
                                emptyIcon.setStyle(
                                        "-fx-font-size: 38px;" +
                                                "-fx-text-fill: #a98bcf;"
                                );

                                Label emptyMessage = new Label(
                                        "No music found for \"" + query + "\""
                                );
                                emptyMessage.setStyle(
                                        "-fx-font-size: 16px;" +
                                                "-fx-font-weight: bold;" +
                                                "-fx-text-fill: #eee8ff;"
                                );

                                Label emptyHint = new Label(
                                        "Try another song, artist or genre."
                                );
                                emptyHint.setStyle(
                                        "-fx-text-fill: #aaa4c2;"
                                );

                                VBox emptyState = new VBox(
                                        12, emptyIcon, emptyMessage, emptyHint
                                );
                                emptyState.setAlignment(Pos.CENTER);
                                emptyState.setPadding(new Insets(45));

                                resultsContainer.getChildren().add(emptyState);

                            } else {

                                statusLabel.setText(
                                        tracks.size() + " tracks found"
                                );

                                for (OnlineTrack track : tracks) {
                                    resultsContainer.getChildren().add(
                                            createOnlineTrackRow(track)
                                    );
                                }
                            }

                            searchButton.setDisable(false);
                            searchButton.setText("Search");
                        }))
                        .exceptionally(error -> {

                            Platform.runLater(() -> {

                                loadingState.setVisible(false);
                                loadingState.setManaged(false);

                                statusLabel.setText(
                                        "Search failed. Check your connection."
                                );

                                Label errorHint = new Label(
                                        "Please try again in a moment."
                                );
                                errorHint.setStyle(
                                        "-fx-text-fill: #aaa4c2;" +
                                                "-fx-padding: 20;"
                                );

                                resultsContainer.getChildren().setAll(errorHint);

                                searchButton.setDisable(false);
                                searchButton.setText("Search");

                                error.printStackTrace();
                            });

                            return null;
                        });

            } catch (Exception error) {

                loadingState.setVisible(false);
                loadingState.setManaged(false);

                statusLabel.setText("Search failed. Check your configuration.");
                searchButton.setDisable(false);
                searchButton.setText("Search");

                error.printStackTrace();
            }
        };

        searchButton.setOnAction(event -> searchAction.run());
        onlineSearchField.setOnAction(event -> searchAction.run());

        explorePage.getChildren().addAll(
                heading,
                subtitle,
                searchBar,
                statusLabel,
                loadingState,
                scrollPane
        );
    }

    private HBox createOnlineTrackRow(OnlineTrack track) {

        ImageView artwork = new ImageView();

        artwork.setFitWidth(58);
        artwork.setFitHeight(58);
        artwork.setPreserveRatio(true);

        if (track.getArtworkUrl() != null &&
                !track.getArtworkUrl().isBlank()) {

            artwork.setImage(new Image(
                    track.getArtworkUrl(),
                    true
            ));
        }

        Label name = new Label(track.getName());
        name.setStyle(
                "-fx-text-fill: white;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;"
        );

        Label artist = new Label(track.getArtist());
        artist.setStyle(
                "-fx-text-fill: #aaa4c2;" +
                        "-fx-font-size: 12px;"
        );

        VBox details = new VBox(5, name, artist);
        details.setAlignment(Pos.CENTER_LEFT);

        Button playButton = new Button("▶");

        playButton.setStyle(
                "-fx-background-color: #766394;" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 20;" +
                        "-fx-min-width: 38px;" +
                        "-fx-min-height: 38px;" +
                        "-fx-cursor: hand;"
        );

        playButton.setOnAction(event -> {
            int index = onlinePlaybackTracks.indexOf(track);
            playOnlineTrack(index);
        });

        HBox row = new HBox(15, artwork, details, playButton);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10));
        row.setStyle(
                "-fx-background-color: #302947;" +
                        "-fx-background-radius: 12;"
        );

        HBox.setHgrow(details, Priority.ALWAYS);

        return row;
    }

    private void setupTooltips() {
        if (playPauseButton != null)
            playPauseButton.setTooltip(new Tooltip("Play / Pause"));

        if (libraryButton != null)
            libraryButton.setTooltip(new Tooltip("Open Music Library"));

        if (favoritesNavButton != null)
            favoritesNavButton.setTooltip(new Tooltip("View Favorites"));

        if (recentlyPlayedNavButton != null)
            recentlyPlayedNavButton.setTooltip(new Tooltip("Recently Played"));

        if (playlistsNavButton != null)
            playlistsNavButton.setTooltip(new Tooltip("Your Playlists"));

        if (exploreNavButton != null)
            exploreNavButton.setTooltip(new Tooltip("Explore Online Music"));

        if (backToPlaylistsButton != null)
            backToPlaylistsButton.setTooltip(new Tooltip("Back to Playlists"));

        if (removeFromPlaylistButton != null)
            removeFromPlaylistButton.setTooltip(new Tooltip("Remove Song"));

        if (favoriteButton != null)
            favoriteButton.setTooltip(new Tooltip("Add to Favorites"));

        if (searchField != null)
            searchField.setTooltip(new Tooltip("Search Your Music"));

        if (volumeSlider != null)
            volumeSlider.setTooltip(new Tooltip("Adjust Volume"));

        if (progressSlider != null)
            progressSlider.setTooltip(new Tooltip("Seek Through Track"));
    }

    private void showToast(String message) {

        if (centerPanel == null ||
                centerPanel.getScene() == null ||
                centerPanel.getScene().getWindow() == null) {
            return;
        }

        javafx.stage.Window owner =
                centerPanel.getScene().getWindow();

        javafx.scene.control.Label toast =
                new javafx.scene.control.Label(message);

        toast.setStyle(
                "-fx-background-color: #302943;" +
                        "-fx-text-fill: #fff4fb;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 13 22 13 22;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #a98bc9;" +
                        "-fx-border-radius: 12;"
        );

        javafx.stage.Popup popup = new javafx.stage.Popup();
        popup.getContent().add(toast);
        popup.setAutoFix(true);

        toast.applyCss();
        toast.autosize();

        double x = owner.getX() + owner.getWidth()
                - toast.getWidth() - 28;
        double y = owner.getY() + owner.getHeight() - 90;

        popup.show(owner, x, y);

        javafx.animation.FadeTransition fade =
                new javafx.animation.FadeTransition(
                        javafx.util.Duration.seconds(0.5), toast
                );

        javafx.animation.PauseTransition pause =
                new javafx.animation.PauseTransition(
                        javafx.util.Duration.seconds(2)
                );

        fade.setFromValue(1);
        fade.setToValue(0);

        pause.setOnFinished(event -> {
            fade.setOnFinished(e -> popup.hide());
            fade.play();
        });

        pause.play();
    }


    @FXML
    private void showNowPlaying() {
        if (centerPanel == null || contentBeforeNowPlaying != null) {
            return;
        }

        // Remember the page the user came from.
        contentBeforeNowPlaying =
                new ArrayList<>(centerPanel.getChildren());

        VBox page = new VBox(22);
        page.setAlignment(Pos.CENTER);
        page.setFillWidth(true);
        page.getStyleClass().add("now-playing-page");

        // Back button and heading
        Button backButton = new Button("←  Back");
        backButton.getStyleClass().add("nav-button");
        backButton.setOnAction(e -> returnFromNowPlaying());

        Label heading = new Label("NOW PLAYING");
        heading.getStyleClass().add("section-label");

        HBox topBar = new HBox(12, backButton, heading);
        topBar.setAlignment(Pos.CENTER_LEFT);

        // Album artwork
        StackPane artCard = new StackPane();
        artCard.setMinSize(280, 280);
        artCard.setPrefSize(320, 320);
        artCard.setMaxSize(320, 320);
        artCard.getStyleClass().add("now-playing-art-card");

        nowPlayingArt = new ImageView();
        nowPlayingArt.setFitWidth(300);
        nowPlayingArt.setFitHeight(300);
        nowPlayingArt.setPreserveRatio(true);
        nowPlayingArt.setSmooth(true);

        Label fallback = new Label("♫");
        nowPlayingFallback = fallback;
        fallback.setStyle("-fx-font-size: 76px; -fx-text-fill: #c5baff;");

        if (albumArt != null && albumArt.getImage() != null) {
            nowPlayingArt.setImage(albumArt.getImage());
            nowPlayingArt.setVisible(true);
            fallback.setVisible(false);
        } else {
            nowPlayingArt.setVisible(false);
        }

        artCard.getChildren().addAll(fallback, nowPlayingArt);

        // Track information
        nowPlayingTitle = new Label(
                songName != null ? songName.getText() : "Nothing Playing"
        );
        nowPlayingTitle.getStyleClass().add("now-playing-title");
        nowPlayingTitle.setWrapText(true);
        nowPlayingTitle.setMaxWidth(500);
        nowPlayingTitle.setAlignment(Pos.CENTER);

        nowPlayingArtist = new Label(
                artistName != null ? artistName.getText() : "Choose a track"
        );
        nowPlayingArtist.getStyleClass().add("now-playing-artist");

        VBox trackInfo = new VBox(7, nowPlayingTitle, nowPlayingArtist);
        trackInfo.setAlignment(Pos.CENTER);

        // Progress slider
        nowPlayingProgressSlider = new Slider(0, 100, 0);
        nowPlayingProgressSlider.setMaxWidth(520);
        nowPlayingProgressSlider.getStyleClass().add("progress-slider");

        nowPlayingProgressSlider.setOnMousePressed(e ->
                changingNowPlayingProgress = true
        );

        nowPlayingProgressSlider.setOnMouseReleased(e -> {
            seekToNowPlayingPosition();
            changingNowPlayingProgress = false;
        });

        nowPlayingCurrentTime = new Label("00:00");
        nowPlayingTotalTime = new Label("00:00");

        nowPlayingCurrentTime.getStyleClass().add("time-label");
        nowPlayingTotalTime.getStyleClass().add("time-label");

        HBox timeLabels = new HBox(
                nowPlayingCurrentTime,
                new Region(),
                nowPlayingTotalTime
        );
        timeLabels.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(timeLabels.getChildren().get(1), Priority.ALWAYS);

        VBox progressArea = new VBox(5, nowPlayingProgressSlider, timeLabels);
        progressArea.setMaxWidth(520);

        // Playback controls
        nowPlayingFavoriteButton = new Button(
                favoriteButton != null ? favoriteButton.getText() : "♡"
        );
        nowPlayingFavoriteButton.getStyleClass().add("transport-button");
        nowPlayingFavoriteButton.setOnAction(e -> {
            toggleFavorite();

            if (favoriteButton != null) {
                nowPlayingFavoriteButton.setText(favoriteButton.getText());
            }
        });

        Button previous = new Button("|◀");
        previous.getStyleClass().add("transport-button");
        previous.setOnAction(e -> previousSong());

        nowPlayingPlayPauseButton = new Button("▶");
        nowPlayingPlayPauseButton.getStyleClass().add("play-button");
        nowPlayingPlayPauseButton.setOnAction(e -> togglePlayPause());

        Button next = new Button("▶|");
        next.getStyleClass().add("transport-button");
        next.setOnAction(e -> nextSong());

        HBox controls = new HBox(
                18,
                nowPlayingFavoriteButton,
                previous,
                nowPlayingPlayPauseButton,
                next
        );
        controls.setAlignment(Pos.CENTER);

        boolean currentlyPlaying =
                mediaPlayer != null &&
                        mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING;

        updateNowPlayingPlayButton(currentlyPlaying);

        page.getChildren().addAll(
                topBar,
                artCard,
                trackInfo,
                progressArea,
                controls
        );

        VBox.setVgrow(artCard, Priority.ALWAYS);

        centerPanel.getChildren().setAll(page);
    }

    private void returnFromNowPlaying() {
        if (centerPanel == null || contentBeforeNowPlaying == null) {
            return;
        }

        centerPanel.getChildren().setAll(contentBeforeNowPlaying);
        contentBeforeNowPlaying = null;

        nowPlayingArt = null;
        nowPlayingTitle = null;
        nowPlayingArtist = null;
        nowPlayingCurrentTime = null;
        nowPlayingTotalTime = null;
        nowPlayingProgressSlider = null;
        nowPlayingPlayPauseButton = null;
        nowPlayingFavoriteButton = null;
        nowPlayingFallback = null;
    }

    private void seekToNowPlayingPosition() {
        if (mediaPlayer == null || nowPlayingProgressSlider == null) {
            return;
        }

        Duration total = mediaPlayer.getTotalDuration();

        if (isValidDuration(total)) {
            double percentage =
                    nowPlayingProgressSlider.getValue() / 100.0;

            mediaPlayer.seek(
                    Duration.millis(total.toMillis() * percentage)
            );
        }
    }

    private void updateNowPlayingPlayButton(boolean playing) {
        if (nowPlayingPlayPauseButton != null) {
            nowPlayingPlayPauseButton.setText(playing ? "Ⅱ" : "▶");
        }
    }
    private void clearNowPlayingState() {
        contentBeforeNowPlaying = null;
        nowPlayingArt = null;
        nowPlayingTitle = null;
        nowPlayingArtist = null;
        nowPlayingCurrentTime = null;
        nowPlayingTotalTime = null;
        nowPlayingProgressSlider = null;
        nowPlayingPlayPauseButton = null;
        nowPlayingFavoriteButton = null;
        nowPlayingFallback = null;
    }
    private void updateQueueHighlight(File song) {
        if (playlistView == null) {
            return;
        }

        int index = filteredSongs.indexOf(song);

        updatingPlaylist = true;

        try {
            playlistView.getSelectionModel().clearSelection();

            if (index >= 0) {
                playlistView.getSelectionModel().select(index);
                playlistView.scrollTo(index);
            }
        } finally {
            updatingPlaylist = false;
        }
    }



}







