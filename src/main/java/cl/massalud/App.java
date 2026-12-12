package cl.massalud;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class App extends Application{

        @Override
        public void start(Stage stage) throws IOException {
            URL fxmlUrl = getClass().getResource("/fxml/VistaPrincipal.fxml");
            if (fxmlUrl == null) {
                throw new IllegalStateException(
                        "No se encontró /fxml/VistaPrincipal.fxml. Verifica que esté en src/main/resources/fxml/."
                );
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            Scene scene = new Scene(root, 1020, 620);
            stage.setTitle("Centro Médico MasSalud — Gestión de Agenda Diaria");
            stage.setMinWidth(900);
            stage.setMinHeight(540);
            stage.setScene(scene);
            stage.show();
        }

        public static void main(String[] args) {
            launch(args);
        }
}
