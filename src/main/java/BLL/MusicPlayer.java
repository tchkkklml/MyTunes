package BLL;

import BE.Song;
import javafx.beans.property.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MusicPlayer {

    private MediaPlayer mediaPlayer; // the real JavaFX player
    private List<Song> queue = new ArrayList<>(); // the list we play from (used by next/previous)

    // These values change while the music plays. The GUI listens to them.
    private final ObjectProperty<Song> currentSong = new SimpleObjectProperty<>();
    private final BooleanProperty playing = new SimpleBooleanProperty(false);
    private final DoubleProperty currentSeconds = new SimpleDoubleProperty(0);
    private final DoubleProperty totalSeconds = new SimpleDoubleProperty(0);

    public ReadOnlyObjectProperty<Song> currentSongProperty() {
        return currentSong;
    }

    public ReadOnlyBooleanProperty playingProperty() {
        return playing;
    }

    public ReadOnlyDoubleProperty currentSecondsProperty() {
        return currentSeconds;
    }

    public ReadOnlyDoubleProperty totalSecondsProperty() {
        return totalSeconds;
    }

    // True if a song has been started at least once
    public boolean hasSong() {
        return mediaPlayer != null;
    }


    // Start playing a song. "newQueue" is the list the song came from.
    public void play(Song song, List<Song> newQueue) throws Exception {
        if (song == null) {
            throw new IllegalArgumentException("No song selected.");
        }
        if (newQueue != null) {
            this.queue = newQueue;
        }

        // Check that the file exists before we try to play it
        File file = new File(song.getFilePath());
        if (!file.exists()) {
            throw new Exception("Audio file does not exist:\n" + song.getFilePath());
        }

        // Stop the old song first
        disposePlayer();

        Media media = new Media(file.toURI().toString());
        mediaPlayer = new MediaPlayer(media);
        currentSong.set(song);
        currentSeconds.set(0);

        // When the file is loaded, we know how long it is
        mediaPlayer.setOnReady(() -> totalSeconds.set(media.getDuration().toSeconds()));

        // Update the current time while playing
        mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) ->
                currentSeconds.set(newTime.toSeconds()));

        // When the song ends, play the next one
        mediaPlayer.setOnEndOfMedia(() -> {
            try {
                next();
            } catch (Exception e) {
                playing.set(false);
            }
        });

        mediaPlayer.play();
        playing.set(true);
    }

    // Pause if the song is playing, play if it is paused
    public void togglePlayPause() {
        if (mediaPlayer == null) {
            return;
        }

        if (mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            mediaPlayer.pause();
            playing.set(false);
        } else {
            mediaPlayer.play();
            playing.set(true);
        }
    }

    // Play the next song in the queue
    public void next() throws Exception {
        if (queue.isEmpty()) {
            return;
        }
        int index = indexOfCurrent();
        int nextIndex = index + 1;

        if (nextIndex >= queue.size()) {
            nextIndex = 0;        // goes back to the start after the last one

        }
        play(queue.get(nextIndex), null);
    }

    // Play the previous song. If the song played more than 3 seconds, restart it instead.
    public void previous() throws Exception {
        if (queue.isEmpty()) {
            return;
        }

        if (mediaPlayer != null && mediaPlayer.getCurrentTime().toSeconds() > 3) {
            mediaPlayer.seek(Duration.ZERO);
            return;
        }

        int index = indexOfCurrent();

        int prevIndex = index - 1;
        if (prevIndex < 0) {
            prevIndex = queue.size() - 1;
        }
        play(queue.get(prevIndex), null);
    }

    // Jump to a position in the song (in seconds)
    public void seek(double seconds) {
        if (mediaPlayer != null) {
            mediaPlayer.seek(Duration.seconds(seconds));
        }
    }

    // when a song is deleted stops the music if that song is the one playing.
    public void stopIfCurrent(Song song) {
        Song current = currentSong.get();
        if (song != null && current != null && current.getId() == song.getId()) {
            disposePlayer();
            currentSong.set(null);
            currentSeconds.set(0);
            totalSeconds.set(0);
        }
    }


    // Find the current song in the queue by ID.
    // We use ID because Song objects are created again every time we reload from the database.
    private int indexOfCurrent() {
        Song current = currentSong.get();
        if (current == null) {
            return -1;
        }
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).getId() == current.getId()) {
                return i;
            }
        }
        return -1;
    }

    // Stop and clean up the old player
    private void disposePlayer() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
            mediaPlayer = null;
        }
        playing.set(false);
    }
}