
package il.cshaifasweng.OCSFMediatorExample.client;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

public class App extends Application {

    private PrimaryController controller;

    @Override
    public void start(Stage stage) {
        controller = new PrimaryController();

        Scene scene = new Scene(controller.createView(), 480, 620);

        stage.setTitle("Tic-Tac-Toe");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    @Override
    public void stop() throws IOException {
        if (controller != null) {
            controller.dispose();
        }

        SimpleClient client = SimpleClient.getClient();

        if (client.isConnected()) {
            client.closeConnection();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
