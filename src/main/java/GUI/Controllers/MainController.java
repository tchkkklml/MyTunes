package GUI.Controllers;

import BE.Playlist;
import BE.Song;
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
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class MainController {
    public TableColumn colPlaylistsName;
    public TableColumn<Playlist, Integer> colPlaylistsSongs;
    public TableColumn<Playlist, String> colPlaylistsTime;
    @FXML private Button btnPlay;

    // Player UI elements
    @FXML private Label lblCurrentSongTitle;
    @FXML private Label lblCurrentSongArtist;
    @FXML private Label lblCurrentTime;
    @FXML private Label lblTotalTime;
    @FXML private Slider sldrSong;

    // Elements for ALL SONGS table and search
    @FXML private TableView<Song> tblAllSongs;
    @FXML private TableColumn<Song, String> colSongTitle;
    @FXML private TableColumn<Song, String> colSongArtist;
    @FXML private TableColumn<Song, String> colSongCategory;
    @FXML private TableColumn<Song, String> colSongTime;
    @FXML private TextField txtFilter;
    @FXML private Label lblSongCount;
    @FXML private Button btnFilter;
    @FXML private TableView<Playlist> tblPlaylists;
    @FXML private ListView<Song> lstPlaylistSongs;

    private final SongManager songManager = new SongManager();
    private final ObservableList<Song> allSongsList = FXCollections.observableArrayList();
    private List<Song> cachedAllSongs;
    private final PlaylistManager playlistManager = new PlaylistManager();
    private final ObservableList<Playlist> playlists = FXCollections.observableArrayList();
    private final ObservableList<Song> playlistSongs = FXCollections.observableArrayList();

    private MediaPlayer mediaPlayer;
    private Song currentSong;
    private boolean isUserDraggingSlider = false;
    private boolean filterActive = false;
    private ObservableList<Song> activeList = allSongsList;

    @FXML
    public void initialize() {
        setupSongTable();
        loadSongs();
        setupPlayer();
        setupPlaylists();
        loadPlaylists();
    }

    private void setupSongTable() {
        colSongTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colSongArtist.setCellValueFactory(new PropertyValueFactory<>("artist"));
        colSongCategory.setCellValueFactory(new PropertyValueFactory<>("category"));

        colSongTime.setCellValueFactory(cellData -> {
            int totalSeconds = cellData.getValue().getDuration();
            String formatted = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60);
            return new SimpleStringProperty(formatted);
        });

        tblAllSongs.setItems(allSongsList);
        if (lblSongCount != null) {
            lblSongCount.textProperty().bind(
                    javafx.beans.binding.Bindings.size(allSongsList).asString("%d songs")
            );
        }

    }

    private void setupPlayer() {
        // Double-click on a song in ALL SONGS starts playback
        tblAllSongs.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Song selected = tblAllSongs.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    playFromList(allSongsList, selected);
                }
            }
        });

        // Track progress slider dragging
        if (sldrSong != null) {
            sldrSong.setOnMousePressed(e -> isUserDraggingSlider = true);
            sldrSong.setOnMouseReleased(e -> {
                if (mediaPlayer != null) {
                    mediaPlayer.seek(Duration.seconds(sldrSong.getValue()));
                }
                isUserDraggingSlider = false;
            });
        }
    }

    private void playSong(Song song) {
        if (song == null) return;

        File file = new File(song.getFilePath());
        if (!file.exists()) {
            showError("File Not Found", "Audio file does not exist:\n" + song.getFilePath());
            return;
        }

        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }

        currentSong = song;
        tblAllSongs.getSelectionModel().select(song);

        // Display current song title & artist in the player bar
        if (lblCurrentSongTitle != null) {
            lblCurrentSongTitle.setText(song.getTitle());
        }
        if (lblCurrentSongArtist != null) {
            lblCurrentSongArtist.setText(song.getArtist());
        }

        Media media = new Media(file.toURI().toString());
        mediaPlayer = new MediaPlayer(media);

        mediaPlayer.setOnReady(() -> {
            double totalSeconds = media.getDuration().toSeconds();
            if (sldrSong != null) {
                sldrSong.setMin(0);
                sldrSong.setMax(totalSeconds);
                sldrSong.setValue(0);
            }
            if (lblTotalTime != null) {
                lblTotalTime.setText(formatTime((int) totalSeconds));
            }
        });

        mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
            if (!isUserDraggingSlider && sldrSong != null) {
                sldrSong.setValue(newTime.toSeconds());
            }
            if (lblCurrentTime != null) {
                lblCurrentTime.setText(formatTime((int) newTime.toSeconds()));
            }
        });

        mediaPlayer.setOnEndOfMedia(() -> onClickBtnNext(null));

        mediaPlayer.play();
        btnPlay.setText("⏸");
    }

    private String formatTime(int totalSeconds) {
        return String.format("%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }

    private String formatTotalTime(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%d:%02d", minutes, seconds);
    }

    // Load all songs from DB into the table
    private void loadSongs() {
        try {
            cachedAllSongs = songManager.getAllSongs();
            allSongsList.setAll(cachedAllSongs);
        } catch (Exception e) {
            showError("Database Error", "Could not load songs: " + e.getMessage());
        }
    }

    public void onClickBtnPrevious(ActionEvent actionEvent) {
        if (activeList.isEmpty()) return;

        if (mediaPlayer != null && mediaPlayer.getCurrentTime().toSeconds() > 3) {
            mediaPlayer.seek(Duration.ZERO);
            return;
        }

        int currentIndex = activeList.indexOf(currentSong);
        int prevIndex = (currentIndex - 1 + activeList.size()) % activeList.size();
        playSong(activeList.get(prevIndex));
    }

    public void onClickBtnPlay(ActionEvent actionEvent) {
        if (mediaPlayer == null) {
            Song selected = tblAllSongs.getSelectionModel().getSelectedItem();
            if (selected == null && !allSongsList.isEmpty()) {
                selected = allSongsList.get(0);
            }
            if (selected != null) {
                playSong(selected);
            }
            return;
        }

        if (mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING) {
            mediaPlayer.pause();
            btnPlay.setText("▶");
        } else {
            mediaPlayer.play();
            btnPlay.setText("⏸");
        }
    }

    private void openWindow(String fxmlFile, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
        Parent root = loader.load();
        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.showAndWait();
    }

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

        loadSongs();
        loadPlaylists();
    }

    public void onClickBtnNext(ActionEvent actionEvent) {
        if (activeList.isEmpty()) return;

        int currentIndex = activeList.indexOf(currentSong);
        int nextIndex = (currentIndex + 1) % activeList.size();
        playSong(activeList.get(nextIndex));
    }

    public void onSldrSong(MouseEvent mouseEvent) {
    }

    // Filter songs by Title or Artist
    public void onClickBtnFilter(ActionEvent actionEvent) {
        if (cachedAllSongs == null) return;

        if (filterActive) {
            // Clear: show all songs again
            txtFilter.clear();
            allSongsList.setAll(cachedAllSongs);
            btnFilter.setText("Filter");
            filterActive = false;
        } else {
            // Filter: only show songs that match
            String query = txtFilter.getText();
            if (query == null || query.trim().isEmpty()) return;
            allSongsList.setAll(songManager.searchSongs(cachedAllSongs, query));
            btnFilter.setText("Clear");
            filterActive = true;
        }
    }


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
                // Stop playback if the deleted song is currently playing
                if (currentSong != null && currentSong.getId() == selectedSong.getId() && mediaPlayer != null) {
                    mediaPlayer.stop();
                    mediaPlayer.dispose();
                    mediaPlayer = null;
                    btnPlay.setText("▶");
                }
                songManager.deleteSong(selectedSong);
                loadSongs();
                loadPlaylists();
            } catch (Exception e) {
                showError("Delete Error", "Could not delete song: " + e.getMessage());
            }
        }
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }


    private void setupPlaylists() {
        tblPlaylists.setItems(playlists);
        colPlaylistsName.setCellValueFactory(
                new PropertyValueFactory<>("name")
        );
        colPlaylistsSongs.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().getSongCount())
        );
        colPlaylistsTime.setCellValueFactory(cell -> {
            int total = ((Playlist) cell.getValue()).getTotalDuration();
            return new SimpleStringProperty(formatTotalTime(total));
        });
        lstPlaylistSongs.setItems(playlistSongs);




        tblPlaylists.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldPlaylist, newPlaylist) -> loadPlaylistSongs());


        lstPlaylistSongs.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Song selected = lstPlaylistSongs.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    playFromList(playlistSongs, selected);
                }
            }
        });
    }

    private void loadPlaylists() {
        try {
            int index = tblPlaylists.getSelectionModel().getSelectedIndex();
            playlists.setAll(playlistManager.getAllPlaylists());
            tblPlaylists.getSelectionModel().select(index);
        } catch (Exception e) {
            showError("Database Error", "Could not load playlists: " + e.getMessage());
        }
    }

    private void loadPlaylistSongs() {
        Playlist selected = tblPlaylists.getSelectionModel().getSelectedItem();
        if (selected == null) {
            playlistSongs.clear();
            return;
        }
        playlistSongs.setAll(selected.getSongs());
    }


    private void playFromList(ObservableList<Song> list, Song song) {
        activeList = list;
        playSong(song);
    }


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

        loadPlaylists();
    }
}