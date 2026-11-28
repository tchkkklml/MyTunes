package GUI.Controllers;

import BE.Song;
import BLL.SongManager;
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
import java.util.Objects;
import java.util.Optional;

public class MainController {
    @FXML private Button btnPlay;

    // Elements for ALL SONGS table and search
    @FXML private TableView<Song> tblAllSongs;
    @FXML private TableColumn<Song, String> colSongTitle;
    @FXML private TableColumn<Song, String> colSongArtist;
    @FXML private TableColumn<Song, String> colSongCategory;
    @FXML private TableColumn<Song, String> colSongTime;
    @FXML private TextField txtFilter;

    private final SongManager songManager = new SongManager();
    private final ObservableList<Song> allSongsList = FXCollections.observableArrayList();
    private List<Song> cachedAllSongs; // Keeps full list for fast filtering

    @FXML
    public void initialize() {
        setupSongTable();
        loadSongs();
    }

    private void setupSongTable() {
        colSongTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colSongArtist.setCellValueFactory(new PropertyValueFactory<>("artist"));
        colSongCategory.setCellValueFactory(new PropertyValueFactory<>("category"));

        // Format duration (seconds) into MM:SS
        colSongTime.setCellValueFactory(cellData -> {
            int totalSeconds = cellData.getValue().getDuration();
            String formatted = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60);
            return new SimpleStringProperty(formatted);
        });

        tblAllSongs.setItems(allSongsList);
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
        System.out.println("BtnPrevious");
    }

    public void onClickBtnPlay(ActionEvent actionEvent) {
        System.out.println("BtnPlay");
        if (Objects.equals(btnPlay.getText(), "▶"))
            btnPlay.setText("⏸");
        else
            btnPlay.setText("▶");
    }
        else btnPlay.setText("▶");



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

    private void openWindow(String fxmlFile, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
        Parent root = loader.load();
        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.showAndWait();
    }

    // Separate helper for New/Edit Song so we can pass SongManager and selected Song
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

        // Refresh table immediately after closing the modal window
        loadSongs();
    }


    public void onClickBtnNext(ActionEvent actionEvent) {
    }

    public void onSldrSong(MouseEvent mouseEvent) {
    }


    // Filter songs by Title or Artist
    public void onClickBtnFilter(ActionEvent actionEvent) {
    }

    public void onClickBtnPlaylistsNew(ActionEvent actionEvent) throws IOException {
        openWindow("/PlaylistNameView.fxml", "New Playlist");
    }

    public void onClickBtnPlaylistsEdit(ActionEvent actionEvent) throws IOException {
        openWindow("/PlaylistNameView.fxml", "Edit Playlist");
    }

    public void onClickBtnPlaylistsDelete(ActionEvent actionEvent) {
    }

    public void onClickBtnUp(ActionEvent actionEvent) {
    }

    public void onClickBtnDown(ActionEvent actionEvent) {
    }

    public void onClickBtnSelectedPDelete(ActionEvent actionEvent) {
    }

    public void onClickBtnTransfer(ActionEvent actionEvent) {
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

        // Confirmation dialog before deleting from DB
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Song");
        confirm.setHeaderText("Delete \"" + selectedSong.getTitle() + "\"?");
        confirm.setContentText("This will remove the song from the library and all playlists.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                songManager.deleteSong(selectedSong);
                loadSongs();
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
}