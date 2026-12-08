package DAL;

import BE.Playlist;
import BE.Song;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DBPlaylistLogic {
    private final DBConnector dbConnector;

    public DBPlaylistLogic() {
        this.dbConnector = new DBConnector();
    }

    // load playlists
    public List<Playlist> getAllPlaylists() throws SQLException {
        List<Playlist> playlists = new ArrayList<>();
        String sql = "SELECT Id, Name FROM Playlist;";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                playlists.add(new Playlist(rs.getInt("Id"), rs.getString("Name")));
            }
        }
        // counts songs in playlist (p)
        for (Playlist p : playlists) {
            p.getSongs().addAll(getSongsInPlaylist(p));
        }
        return playlists;
    }

    // inserts a new playlist
    public Playlist createPlaylist(String name) throws SQLException {
        String sql = "INSERT INTO Playlist (Name) VALUES (?);";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, name);
            stmt.executeUpdate();

            Playlist playlist = new Playlist(-1, name);
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    playlist.setId(keys.getInt(1));
                }
            }
            return playlist;
        }
    }

    // changing the name of the plasylist
    public void updatePlaylist(Playlist playlist) throws SQLException {
        String sql = "UPDATE Playlist SET Name=? WHERE Id=?;";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, playlist.getName());
            stmt.setInt(2, playlist.getId());
            stmt.executeUpdate();
        }
    }

    // deletes the playlist
    public void deletePlaylist(Playlist playlist) throws SQLException {
        String sql = "DELETE FROM Playlist WHERE Id=?;";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, playlist.getId());
            stmt.executeUpdate();
        }
    }

    // gets all the songs
    public List<Song> getSongsInPlaylist(Playlist playlist) throws SQLException {
        List<Song> songs = new ArrayList<>();
        String sql = "SELECT s.Id, s.Title, s.Artist, s.Category, s.Duration, s.FilePath "
                + "FROM PlaylistSong ps "
                + "JOIN Song s ON s.Id = ps.SongId "
                + "WHERE ps.PlaylistId = ? "
                + "ORDER BY ps.Position;";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, playlist.getId());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    songs.add(new Song(
                            rs.getInt("Id"),
                            rs.getString("Title"),
                            rs.getString("Artist"),
                            rs.getString("Category"),
                            rs.getInt("Duration"),
                            rs.getString("FilePath")));
                }
            }
        }
        return songs;
    }

    //adds a song to the end of the playlist
    public void addSongToPlaylist(Playlist playlist, Song song) throws SQLException {
        String sql = "INSERT INTO PlaylistSong (PlaylistId, SongId, Position) "
                + "SELECT ?, ?, ISNULL(MAX(Position), 0) + 1 "
                + "FROM PlaylistSong WHERE PlaylistId = ?;";

        runUpdate(sql, playlist.getId(), song.getId(), playlist.getId());
    }

    // removes and moves the next ones up
    public void removeSongFromPlaylist(Playlist playlist, int position) throws SQLException {
        runUpdate("DELETE FROM PlaylistSong WHERE PlaylistId = ? AND Position = ?;",
                playlist.getId(), position);
        runUpdate("UPDATE PlaylistSong SET Position = Position - 1 WHERE PlaylistId = ? AND Position > ?;",
                playlist.getId(), position);
    }

    // swaps 2 songs
    public void swapPositions(Playlist playlist, int posA, int posB) throws SQLException {
        int id = playlist.getId();
        runUpdate("UPDATE PlaylistSong SET Position = -1 WHERE PlaylistId = ? AND Position = ?;", id, posA);
        runUpdate("UPDATE PlaylistSong SET Position = ? WHERE PlaylistId = ? AND Position = ?;", posA, id, posB);
        runUpdate("UPDATE PlaylistSong SET Position = ? WHERE PlaylistId = ? AND Position = -1;", posB, id);
    }


    private void runUpdate(String sql, int... values) throws SQLException {
        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            for (int i = 0; i < values.length; i++) {
                stmt.setInt(i + 1, values[i]);
            }
            stmt.executeUpdate();
        }
    }
}