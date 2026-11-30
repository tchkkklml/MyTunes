package GUI.Controllers;

import javafx.embed.swing.JFXPanel;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import BE.Song;
import BLL.SongManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import javafx.scene.Node;

public class EditSongController {

    public TextField txtFilePath;
    public TextField txtTitle;
    public TextField txtArtist;
    public ComboBox<String> listCategory;

    @FXML private Button onBtnCancel;
    @FXML private Button onBtnSave;

    private SongManager songManager = new SongManager();
    private Song songToEdit; // null for New Song, existing Song object for Edit Song
    private int songDuration = 0; // Duration in seconds for DB

    @FXML
    public void initialize() {
        setupCategories();
    }

    // Receive SongManager from MainController
    public void setSongManager(SongManager songManager) {
        this.songManager = songManager;
    }

    // Populate fields when editing an existing song
    public void setSong(Song song) {
        this.songToEdit = song;
        if (song != null) {
            txtTitle.setText(song.getTitle());
            txtArtist.setText(song.getArtist());
            listCategory.setValue(song.getCategory());
            txtFilePath.setText(song.getFilePath());
            this.songDuration = song.getDuration();
        }
    }

    // Fill the ComboBox with standard music genres
    private void setupCategories() {
        listCategory.getItems().addAll(
                "Pop",
                "Rock",
                "Hip-Hop",
                "Electronic",
                "Jazz",
                "Classical",
                "R&B",
                "Metal",
                "Indie",
                "Other"
        );
        listCategory.setValue("Pop");
    }



    @FXML private Button onBtnCancel;
    @FXML private Button onBtnSave;


    @FXML
    private void onBtnChoose(ActionEvent actionEvent) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Audio File");

        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Audio Files (*.mp3, *.wav)", "*.mp3", "*.wav")
        );

        Stage currentStage = (Stage) txtFilePath.getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(currentStage);

        if (selectedFile != null) {
            txtFilePath.setText(selectedFile.getAbsolutePath());

            // Auto-detect track duration in seconds for the database
            Media media = new Media(selectedFile.toURI().toString());
            MediaPlayer tempPlayer = new MediaPlayer(media);
            tempPlayer.setOnReady(() -> {
                songDuration = (int) media.getDuration().toSeconds();

                // Auto-fill Title from filename if txtTitle is empty
                if (txtTitle.getText() == null || txtTitle.getText().trim().isEmpty()) {
                    String name = selectedFile.getName();
                    int dotIndex = name.lastIndexOf('.');
                    txtTitle.setText(dotIndex > 0 ? name.substring(0, dotIndex) : name);
                }
                tempPlayer.dispose();
            });
        }
    }

    @FXML
    private void onBtnCancel(ActionEvent actionEvent) {
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.close();

    }

    @FXML
    private void onBtnSave(ActionEvent actionEvent) {
        try {
            String title = txtTitle.getText();
            String artist = txtArtist.getText();
            String category = listCategory.isEditable()
                    ? listCategory.getEditor().getText()
                    : listCategory.getValue();
            String filePath = txtFilePath.getText();

            if (songToEdit == null) {
                // Save new song to DB
                songManager.createSong(title, artist, category, songDuration, filePath);
            } else {
                // Update existing song in DB
                songManager.updateSong(songToEdit, title, artist, category, songDuration, filePath);
            }

            // Close window only if save succeeded
            Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
            stage.close();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Save Error");
            alert.setHeaderText("Could not save song");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }

        Stage stage = (Stage) onBtnSave.getScene().getWindow();
        stage.close();
    }
}