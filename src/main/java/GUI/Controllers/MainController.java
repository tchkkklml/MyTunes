package GUI.Controllers;

import BE.Playlist;
import BE.Song;
import BLL.MusicPlayer;
import BLL.PlaylistManager;
import BLL.SongManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class MainController {

    // Playlist table columns
    public TableColumn<Playlist, String> colPlaylistsName;
    public TableColumn<Playlist, Integer> colPlaylistsSongs;
    public TableColumn<Playlist, String> colPlaylistsTime;

    //  Player UI elements
    @FXML private Button btnPlay;
    @FXML private Label lblCurrentSongTitle;
    @FXML private Label lblCurrentSongArtist;
    @FXML private Label lblCurrentTime;
    @FXML private Label lblTotalTime;
    @FXML private Slider sldrSong;

    //  ALL SONGS table and search
    @FXML private TableView<Song> tblAllSongs;
    @FXML private TableColumn<Song, String> colSongTitle;
    @FXML private TableColumn<Song, String> colSongArtist;
    @FXML private TableColumn<Song, String> colSongCategory;
    @FXML private TableColumn<Song, String> colSongTime;
    @FXML private TextField txtFilter;
    @FXML private Label lblSongCount;
    @FXML private Button btnFilter;

    //  Playlists
    @FXML private TableView<Playlist> tblPlaylists;
    @FXML private ListView<Song> lstPlaylistSongs;

    //  BLL objects (the GUI only talks to these)
    private final SongManager songManager = new SongManager();
    private final PlaylistManager playlistManager = new PlaylistManager();
    private final MusicPlayer musicPlayer = new MusicPlayer();

    //  Data shown in the tables
    private final ObservableList<Song> allSongsList = FXCollections.observableArrayList();
    private final ObservableList<Playlist> playlists = FXCollections.observableArrayList();
    private final ObservableList<Song> playlistSongs = FXCollections.observableArrayList();
    private List<Song> cachedAllSongs; // all songs from the database (used for the filter)

    //  Small GUI states
    private boolean isUserDraggingSlider = false;
    private boolean filterActive = false;

    // Runs once when the window opens
    @FXML
    public void initialize() {
        setupSongTable();
        loadSongs();
        setupPlayer();
        setupPlaylists();
        loadPlaylists();
    }


    // Connect the ALL SONGS table columns to the Song data
    private void setupSongTable() {
        colSongTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colSongArtist.setCellValueFactory(new PropertyValueFactory<>("artist"));
        colSongCategory.setCellValueFactory(new PropertyValueFactory<>("category"));

        // Show the duration as mm:ss
        colSongTime.setCellValueFactory(cellData -> {
            int totalSeconds = cellData.getValue().getDuration();
            String formatted = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60);
            return new SimpleStringProperty(formatted);
        });

        tblAllSongs.setItems(allSongsList);

        // Show how many songs we have
        if (lblSongCount != null) {
            lblSongCount.textProperty().bind(
                    javafx.beans.binding.Bindings.size(allSongsList).asString("%d songs")
            );
        }
    }

    // Connect the player controls to the MusicPlayer (BLL)
    private void setupPlayer() {
        // Double click on a song starts playing it
        tblAllSongs.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Song selected = tblAllSongs.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    playFromList(allSongsList, selected);
                }
            }
        });

        // Slider: while dragging we do not move it automatically.
        // When the mouse is released we tell the player to jump to that second.
        if (sldrSong != null) {
            sldrSong.setOnMousePressed(e -> isUserDraggingSlider = true);
            sldrSong.setOnMouseReleased(e -> {
                musicPlayer.seek(sldrSong.getValue());
                isUserDraggingSlider = false;
            });
        }

        // When the song changes, show its title and artist
        musicPlayer.currentSongProperty().addListener((obs, oldSong, song) -> {
            lblCurrentSongTitle.setText(song == null ? "" : song.getTitle());
            lblCurrentSongArtist.setText(song == null ? "" : song.getArtist());
            if (song != null) {
                tblAllSongs.getSelectionModel().select(song);
            }
        });

        // Change the play button icon
        musicPlayer.playingProperty().addListener((obs, wasPlaying, isPlaying) ->
                btnPlay.setText(isPlaying ? "⏸" : "▶"));

        // Move the slider and the time label while the song plays
        musicPlayer.currentSecondsProperty().addListener((obs, oldValue, newValue) -> {
            if (!isUserDraggingSlider) {
                sldrSong.setValue(newValue.doubleValue());
            }
            lblCurrentTime.setText(formatTime(newValue.intValue()));
        });

        // When we know the song length, set the slider size and the total time label
        musicPlayer.totalSecondsProperty().addListener((obs, oldValue, newValue) -> {
            sldrSong.setMin(0);
            sldrSong.setMax(newValue.doubleValue());
            lblTotalTime.setText(formatTime(newValue.intValue()));
        });
    }

    // Connect the playlist table and the songs list
    private void setupPlaylists() {
        tblPlaylists.setItems(playlists);
        lstPlaylistSongs.setItems(playlistSongs);

        colPlaylistsName.setCellValueFactory(new PropertyValueFactory<>("name"));

        colPlaylistsSongs.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().getSongCount()));

        colPlaylistsTime.setCellValueFactory(cell -> {
            int total = cell.getValue().getTotalDuration();
            return new SimpleStringProperty(formatTotalTime(total));
        });

        // When another playlist is selected, show its songs
        tblPlaylists.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldPlaylist, newPlaylist) -> loadPlaylistSongs());

        // Double click on a song inside a playlist starts playing it
        lstPlaylistSongs.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Song selected = lstPlaylistSongs.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    playFromList(playlistSongs, selected);
                }
            }
        });
    }


    //  LOADING DATA


    // Load all songs from the database into the table
    private void loadSongs() {
        try {
            cachedAllSongs = songManager.getAllSongs();
            allSongsList.setAll(cachedAllSongs);
        } catch (Exception e) {
            showError("Database Error", "Could not load songs: " + e.getMessage());
        }
    }

    // Load all playlists from the database and keep the old selection
    private void loadPlaylists() {
        try {
            int index = tblPlaylists.getSelectionModel().getSelectedIndex();
            playlists.setAll(playlistManager.getAllPlaylists());
            tblPlaylists.getSelectionModel().select(index);
        } catch (Exception e) {
            showError("Database Error", "Could not load playlists: " + e.getMessage());
        }
    }

    // Show the songs of the selected playlist
    private void loadPlaylistSongs() {
        Playlist selected = tblPlaylists.getSelectionModel().getSelectedItem();
        if (selected == null) {
            playlistSongs.clear();
            return;
        }
        playlistSongs.setAll(selected.getSongs());
    }


    //  PLAYER BUTTONS

    // Play a song from a list (the list is used for next / previous)
    private void playFromList(ObservableList<Song> list, Song song) {
        try {
            musicPlayer.play(song, list);
        } catch (Exception e) {
            showError("Playback Error", e.getMessage());
        }
    }

    public void onClickBtnPlay(ActionEvent actionEvent) {
        // Nothing played yet: start with the selected song (or the first one)
        if (!musicPlayer.hasSong()) {
            Song selected = tblAllSongs.getSelectionModel().getSelectedItem();
            if (selected == null && !allSongsList.isEmpty()) {
                selected = allSongsList.get(0);
            }
            if (selected != null) {
                playFromList(allSongsList, selected);
            }
            return;
        }
        // Otherwise pause or continue
        musicPlayer.togglePlayPause();
    }

    public void onClickBtnNext(ActionEvent actionEvent) {
        try {
            musicPlayer.next();
        } catch (Exception e) {
            showError("Playback Error", e.getMessage());
        }
    }

    public void onClickBtnPrevious(ActionEvent actionEvent) {
        try {
            musicPlayer.previous();
        } catch (Exception e) {
            showError("Playback Error", e.getMessage());
        }
    }

    // Kept because the FXML file may use it
    public void onSldrSong(MouseEvent mouseEvent) {
    }


    //  SEARCH / FILTER

    // Filter songs by title or artist. Press again to clear the filter.
    public void onClickBtnFilter(ActionEvent actionEvent) {
        if (cachedAllSongs == null) return;

        if (filterActive) {
            // Clear: show all songs again
            txtFilter.clear();
            allSongsList.setAll(cachedAllSongs);
            btnFilter.setText("Filter");
            filterActive = false;
        } else {
            // Filter: show only matching songs
            String query = txtFilter.getText();
            if (query == null || query.trim().isEmpty()) return;
            allSongsList.setAll(songManager.searchSongs(cachedAllSongs, query));
            btnFilter.setText("Clear");
            filterActive = true;
        }
    }


    //  SONG BUTTONS (New / Edit / Delete)

    public void onClickBtnAllSongsNew(ActionEvent actionEvent) throws IOException {
        openSongWindow(null, "New Song");
    }

    public void onClickBtnAllSongsEdit(ActionEvent actionEvent) throws IOException {
        Song selectedSong = tblAllSongs.getSelectionModel().getSelectedItem();
        if (selectedSong == null) {
            showError("No Selection", "Please select a song to edit.");
            return;
        }
        openSongWindow(selectedSong, "Edit Song");
    }

    public void onClickBtnAllSongsDelete(ActionEvent actionEvent) {
        Song selectedSong = tblAllSongs.getSelectionModel().getSelectedItem();
        if (selectedSong == null) {
            showError("No Selection", "Please select a song to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Song");
        confirm.setHeaderText("Delete \"" + selectedSong.getTitle() + "\"?");
        confirm.setContentText("This will remove the song from the library and all playlists.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                // Stop the music if this song is playing right now
                musicPlayer.stopIfCurrent(selectedSong);

                songManager.deleteSong(selectedSong);
                loadSongs();
                loadPlaylists();
            } catch (Exception e) {
                showError("Delete Error", "Could not delete song: " + e.getMessage());
            }
        }
    }


    //  PLAYLIST BUTTONS

    public void onClickBtnPlaylistsNew(ActionEvent actionEvent) throws IOException {
        openPlaylistWindow(null, "New Playlist");
    }

    public void onClickBtnPlaylistsEdit(ActionEvent actionEvent) throws IOException {
        Playlist selected = tblPlaylists.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("No Selection", "Please select a playlist to edit.");
            return;
        }
        openPlaylistWindow(selected, "Edit Playlist");
    }

    public void onClickBtnPlaylistsDelete(ActionEvent actionEvent) {
        Playlist selected = tblPlaylists.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("No Selection", "Please select a playlist to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Playlist");
        confirm.setHeaderText("Delete \"" + selected.getName() + "\"?");
        confirm.setContentText("The songs themselves will not be deleted.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                playlistManager.deletePlaylist(selected);
                loadPlaylists();
            } catch (Exception e) {
                showError("Delete Error", "Could not delete playlist: " + e.getMessage());
            }
        }
    }

    // Move the selected song in the playlist one step up
    public void onClickBtnUp(ActionEvent actionEvent) {
        Playlist playlist = tblPlaylists.getSelectionModel().getSelectedItem();
        int index = lstPlaylistSongs.getSelectionModel().getSelectedIndex();
        if (playlist == null || index < 0) return;

        try {
            if (playlistManager.moveUp(playlist, index)) {
                loadPlaylists();
                lstPlaylistSongs.getSelectionModel().select(index - 1);
            }
        } catch (Exception e) {
            showError("Could not move song", e.getMessage());
        }
    }

    // Move the selected song in the playlist one step down
    public void onClickBtnDown(ActionEvent actionEvent) {
        Playlist playlist = tblPlaylists.getSelectionModel().getSelectedItem();
        int index = lstPlaylistSongs.getSelectionModel().getSelectedIndex();
        if (playlist == null || index < 0) return;

        try {
            if (playlistManager.moveDown(playlist, index, playlistSongs.size())) {
                loadPlaylists();
                lstPlaylistSongs.getSelectionModel().select(index + 1);
            }
        } catch (Exception e) {
            showError("Could not move song", e.getMessage());
        }
    }

    // Remove the selected song from the playlist
    public void onClickBtnSelectedPDelete(ActionEvent actionEvent) {
        Playlist playlist = tblPlaylists.getSelectionModel().getSelectedItem();
        int index = lstPlaylistSongs.getSelectionModel().getSelectedIndex();
        try {
            playlistManager.removeSong(playlist, index);
            loadPlaylists();
        } catch (Exception e) {
            showError("Could not remove song", e.getMessage());
        }
    }

    // Add the selected song (from ALL SONGS) to the selected playlist
    public void onClickBtnTransfer(ActionEvent actionEvent) {
        Playlist playlist = tblPlaylists.getSelectionModel().getSelectedItem();
        Song song = tblAllSongs.getSelectionModel().getSelectedItem();
        try {
            playlistManager.addSong(playlist, song);
            loadPlaylists();
        } catch (Exception e) {
            showError("Could not add song", e.getMessage());
        }
    }


    //  OPEN OTHER WINDOWS


    // Open the New / Edit Song window
    private void openSongWindow(Song songToEdit, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/EditSongView.fxml"));
        Parent root = loader.load();

        EditSongController controller = loader.getController();
        controller.setSongManager(songManager);
        controller.setSong(songToEdit);

        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.showAndWait();

        // Reload after the window is closed
        loadSongs();
        loadPlaylists();
    }

    // Open the New / Rename Playlist window
    private void openPlaylistWindow(Playlist playlistToEdit, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/PlaylistNameView.fxml"));
        Parent root = loader.load();

        PlaylistNameController controller = loader.getController();
        controller.setPlaylist(playlistToEdit);

        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.showAndWait();

        // Reload after the window is closed
        loadPlaylists();
    }


    // Show an error window
    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Format seconds as m:ss (for the player)
    private String formatTime(int totalSeconds) {
        return String.format("%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }

    // Format seconds as h:mm:ss or m:ss (for the playlist total time)
    private String formatTotalTime(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%d:%02d", minutes, seconds);
    }
}