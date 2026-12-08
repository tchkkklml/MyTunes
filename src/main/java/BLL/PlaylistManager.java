package BLL;

import BE.Playlist;
import BE.Song;
import DAL.DBPlaylistLogic;

import java.sql.SQLException;
import java.util.List;

public class PlaylistManager {
    private final DBPlaylistLogic playlistLogic;

    public PlaylistManager() {
        this.playlistLogic = new DBPlaylistLogic();
    }

    public List<Playlist> getAllPlaylists() throws SQLException {
        return playlistLogic.getAllPlaylists();
    }

    public Playlist createPlaylist(String name) throws Exception {
        validateName(name);
        return playlistLogic.createPlaylist(name.trim());
    }

    public void renamePlaylist(Playlist playlist, String name) throws Exception {
        if (playlist == null) {
            throw new IllegalArgumentException("No playlist selected.");
        }
        validateName(name);
        playlist.setName(name.trim());
        playlistLogic.updatePlaylist(playlist);
    }

    public void deletePlaylist(Playlist playlist) throws Exception {
        if (playlist == null) {
            throw new IllegalArgumentException("No playlist selected.");
        }
        playlistLogic.deletePlaylist(playlist);
    }

    public List<Song> getSongsInPlaylist(Playlist playlist) throws SQLException {
        return playlistLogic.getSongsInPlaylist(playlist);
    }

    public void addSong(Playlist playlist, Song song) throws Exception {
        if (playlist == null || song == null) {
            throw new IllegalArgumentException("Please select a playlist and a song.");
        }
        playlistLogic.addSongToPlaylist(playlist, song);
    }


    public void removeSong(Playlist playlist, int index) throws Exception {
        if (playlist == null || index < 0) {
            throw new IllegalArgumentException("Please select a song in the playlist.");
        }
        playlistLogic.removeSongFromPlaylist(playlist, index + 1);
    }


    public boolean moveUp(Playlist playlist, int index) throws SQLException {
        if (index <= 0) {
            return false;
        }
        playlistLogic.swapPositions(playlist, index + 1, index);
        return true;
    }


    public boolean moveDown(Playlist playlist, int index, int listSize) throws SQLException {
        if (index < 0 || index >= listSize - 1) {
            return false;
        }
        playlistLogic.swapPositions(playlist, index + 1, index + 2);
        return true;
    }

    private void validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Playlist name cannot be empty.");
        }
    }
}