package cl.massalud;

import cl.massalud.controller.PrincipalController;
import cl.massalud.dao.AtencionMedicaDAO;
import cl.massalud.dao.PacienteDAO;
import cl.massalud.dao.impl.AtencionMedicaDAOImpl;
import cl.massalud.dao.impl.PacienteDAOImpl;
import cl.massalud.repository.AgendaRepository;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        URL fxmlUrl = getClass().getResource("/fxml/VistaPrincipal.fxml");
        if (fxmlUrl == null) {
            throw new IllegalStateException(
                    "No se encontró /fxml/VistaPrincipal.fxml. Verifica que esté en src/main/resources/fxml/."
            );
        }

        // Ensamblaje de capas: DAO concretos inyectados al Repository mediante sus interfaces
        AtencionMedicaDAO atencionDAO = new AtencionMedicaDAOImpl();
        PacienteDAO pacienteDAO = new PacienteDAOImpl();
        AgendaRepository repository = new AgendaRepository(atencionDAO, pacienteDAO);

        FXMLLoader loader = new FXMLLoader(fxmlUrl);
        Parent root = loader.load();

        PrincipalController controller = loader.getController();
        controller.setRepository(repository);

        Scene scene = new Scene(root, 1080, 620);
        stage.setTitle("Centro Médico MasSalud — Gestión de Agenda Diaria");
        stage.setMinWidth(940);
        stage.setMinHeight(540);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}