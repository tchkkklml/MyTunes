package GUI.Controllers;

import BE.Playlist;
import BLL.PlaylistManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class PlaylistNameController {
    public TextField txtName;
    private final PlaylistManager playlistManager = new PlaylistManager();
    private Playlist playlistToEdit; // null = new playlist
    @FXML
    private Button onBtnCancel;

    public void setPlaylist(Playlist playlist) {
        this.playlistToEdit = playlist;
        if (playlist != null) {
            txtName.setText(playlist.getName());
        }
    }

    public void onBtnCancel(ActionEvent actionEvent) {

        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.close();
    }

    public void onBtnSave(ActionEvent actionEvent) { try {
        if (playlistToEdit == null) {
            playlistManager.createPlaylist(txtName.getText());
        } else {
            playlistManager.renamePlaylist(playlistToEdit, txtName.getText());
        }
        // Close the window only if saving worked
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.close();
    } catch (Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Save Error");
        alert.setHeaderText("Could not save playlist");
        alert.setContentText(e.getMessage());
        alert.showAndWait();
    }
    }
}

