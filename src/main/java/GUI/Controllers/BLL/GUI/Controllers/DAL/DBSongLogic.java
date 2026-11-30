package GUI.Controllers.BLL.GUI.Controllers.DAL;

import GUI.Controllers.BLL.GUI.Controllers.BE.Song;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DBSongLogic {
    private final DBConnector dbConnector;

    public DBSongLogic() {
        this.dbConnector = new DBConnector();
    }

    // Load all songs from the database
    public List<Song> getAllSongs() throws SQLException {
        List<Song> songs = new ArrayList<>();
        String sql = "SELECT Id, Title, Artist, Category, Duration, FilePath FROM Song;";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("Id");
                String title = rs.getString("Title");
                String artist = rs.getString("Artist");
                String category = rs.getString("Category");
                int duration = rs.getInt("Duration");
                String filePath = rs.getString("FilePath");

                songs.add(new Song(id, title, artist, category, duration, filePath));
            }
        }
        return songs;
    }

    // Insert a new song into the database and set its generated ID
    public Song createSong(Song song) throws SQLException {
        String sql = "INSERT INTO Song (Title, Artist, Category, Duration, FilePath) VALUES (?, ?, ?, ?, ?);";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, song.getTitle());
            stmt.setString(2, song.getArtist());
            stmt.setString(3, song.getCategory());
            stmt.setInt(4, song.getDuration());
            stmt.setString(5, song.getFilePath());

            stmt.executeUpdate();

            // Get the auto-generated ID from SQL Server
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    song.setId(generatedKeys.getInt(1));
                }
            }
        }
        return song;
    }

    // Update an existing song in the database
    public void updateSong(Song song) throws SQLException {
        String sql = "UPDATE Song SET Title=?, Artist=?, Category=?, Duration=?, FilePath=? WHERE Id=?;";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, song.getTitle());
            stmt.setString(2, song.getArtist());
            stmt.setString(3, song.getCategory());
            stmt.setInt(4, song.getDuration());
            stmt.setString(5, song.getFilePath());
            stmt.setInt(6, song.getId());

            stmt.executeUpdate();
        }
    }

    // Delete a song from the database by its ID
    public void deleteSong(Song song) throws SQLException {
        String sql = "DELETE FROM Song WHERE Id=?;";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, song.getId());
            stmt.executeUpdate();
        }
    }
}