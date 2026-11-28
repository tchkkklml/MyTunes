package GUI.Controllers.BLL.GUI.Controllers.GUI;

import GUI.Controllers.BLL.GUI.Controllers.BLL.DBConection;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

public class MyTunesApp extends Application {
    @Override
    public void start(Stage stage) throws IOException, SQLException {
        DBConection.setConnection();
        FXMLLoader fxmlLoader = new FXMLLoader(MyTunesApp.class.getResource("/MainView.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        stage.setTitle("MyTunes");
        stage.setScene(scene);
        stage.setMaximized(true); //opens window in full size but still as a window (not full screen mode)
        stage.show();
    }
}
