package BLL;

import BE.Song;
import DAL.DBSongLogic;

import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;  

public class SongManager {
    private final DBSongLogic songLogic;

    public SongManager() {
        this.songLogic = new DBSongLogic();
    }

    // Load all songs from the database via DAL
    public List<Song> getAllSongs() throws SQLException {
        return songLogic.getAllSongs();
    }

    // Validate and create a new song in the database
    public Song createSong(String title, String artist, String category, int duration, String filePath) throws Exception {
        validateSongInput(title, artist, category, duration, filePath);

        Song newSong = new Song(
                -1, // Temporary ID before SQL Server generates the real one
                title.trim(),
                artist.trim(),
                category.trim(),
                duration,
                filePath.trim()
        );

        return songLogic.createSong(newSong);
    }

    // Validate and update an existing song in the database
    public void updateSong(Song songToUpdate, String title, String artist, String category, int duration, String filePath) throws Exception {
        if (songToUpdate == null) {
            throw new IllegalArgumentException("No song selected for editing.");
        }

        validateSongInput(title, artist, category, duration, filePath);

        songToUpdate.setTitle(title.trim());
        songToUpdate.setArtist(artist.trim());
        songToUpdate.setCategory(category.trim());
        songToUpdate.setDuration(duration);
        songToUpdate.setFilePath(filePath.trim());

        songLogic.updateSong(songToUpdate);
    }

    // Delete a song from the database
    public void deleteSong(Song song) throws Exception {
        if (song == null) {
            throw new IllegalArgumentException("No song selected for deletion.");
        }
        songLogic.deleteSong(song);
    }
    // Filter songs by title or artist (case-insensitive) for the search bar
    public List<Song> searchSongs(List<Song> allSongs, String query) {
        if (query == null || query.trim().isEmpty()) {
            return allSongs;
        }

        String lowerCaseQuery = query.trim().toLowerCase();

        return allSongs.stream()
                .filter(song -> song.getTitle().toLowerCase().contains(lowerCaseQuery)
                        || song.getArtist().toLowerCase().contains(lowerCaseQuery))
                .collect(Collectors.toList());
    }
    public int getAudioDuration(File file) throws Exception {
        try {
            AudioFile audioFile = AudioFileIO.read(file);
            return audioFile.getAudioHeader().getTrackLength();
        } catch (Exception e) {
            throw new Exception("can't read the length of this file.");
        }
    }


    // Central validation rule for song fields before saving to DB
    private void validateSongInput(String title, String artist, String category, int duration, String filePath) throws IllegalArgumentException {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Song title cannot be empty.");
        }
        if (artist == null || artist.trim().isEmpty()) {
            throw new IllegalArgumentException("Artist name cannot be empty.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Please select or enter a category.");
        }
        if (duration < 0) {
            throw new IllegalArgumentException("Song duration cannot be negative.");
        }
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Please choose an audio file.");
        }

        File file = new File(filePath.trim());
        if (!file.exists() && !filePath.startsWith("music/")) {
            throw new IllegalArgumentException("Selected audio file does not exist on disk.");
        }
    }
}