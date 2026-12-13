package cl.massalud.controller;



import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;
import cl.massalud.exception.ReglaNegocioException;
import cl.massalud.model.AtencionMedica;
import cl.massalud.model.GestionableAgenda;
import cl.massalud.repository.AgendaRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class PrincipalController {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private TextField txtBuscar;
    @FXML private Label lblResumen;
    @FXML private TableView<AtencionMedica> tablaAtenciones;

    @FXML private TableColumn<AtencionMedica, String> colCodigo;
    @FXML private TableColumn<AtencionMedica, String> colFechaHora;
    @FXML private TableColumn<AtencionMedica, String> colTipo;
    @FXML private TableColumn<AtencionMedica, String> colPaciente;
    @FXML private TableColumn<AtencionMedica, String> colProfesional;
    @FXML private TableColumn<AtencionMedica, String> colDuracion;
    @FXML private TableColumn<AtencionMedica, String> colCosto;
    @FXML private TableColumn<AtencionMedica, String> colEstado;

    private final ObservableList<AtencionMedica> listaAtenciones = FXCollections.observableArrayList();
    private FilteredList<AtencionMedica> listaFiltrada;
    private AgendaRepository repository;

    @FXML
    public void initialize() {
        configurarColumnas();
        configurarFiltroDinamico();
        actualizarResumen();
    }

    /**
     * Recibe el Repository inyectado desde App.java y realiza la carga inicial desde BD.
     */
    public void setRepository(AgendaRepository repository) {
        this.repository = repository;
        cargarAtenciones();
    }

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getCodigoAtencion()));

        colFechaHora.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getFechaHora().format(FORMATO_FECHA)));

        colTipo.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getTipoAtencion()));

        colPaciente.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getPaciente().toString()));

        colProfesional.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getNombreProfesional()));

        colDuracion.setCellValueFactory(data -> {
            AtencionMedica atencion = data.getValue();
            int minutos = (atencion instanceof GestionableAgenda gestionable)
                    ? gestionable.calcularDuracionTotal()
                    : atencion.getDuracionBaseMinutos();
            return new SimpleStringProperty(minutos + " min");
        });

        colCosto.setCellValueFactory(data ->
                new SimpleStringProperty(String.format("$%,d", data.getValue().calcularCostoTotal())));

        colEstado.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEstado().toString()));
    }

    private void configurarFiltroDinamico() {
        listaFiltrada = new FilteredList<>(listaAtenciones, p -> true);
        txtBuscar.textProperty().addListener((obs, anterior, nuevo) -> {
            String filtro = (nuevo == null) ? "" : nuevo.trim().toLowerCase();
            listaFiltrada.setPredicate(atencion -> {
                if (filtro.isEmpty()) {
                    return true;
                }
                return atencion.getCodigoAtencion().toLowerCase().contains(filtro)
                        || atencion.getPaciente().getRut().toLowerCase().contains(filtro)
                        || atencion.getPaciente().getNombreCompleto().toLowerCase().contains(filtro)
                        || atencion.getNombreProfesional().toLowerCase().contains(filtro)
                        || atencion.getEstado().toString().toLowerCase().contains(filtro)
                        || atencion.getTipoAtencion().toLowerCase().contains(filtro);
            });
            actualizarResumen();
        });
        tablaAtenciones.setItems(listaFiltrada);
    }

    public void cargarAtenciones() {
        if (repository == null) {
            return;
        }
        try {
            List<AtencionMedica> atenciones = repository.listarAtenciones();
            listaAtenciones.setAll(atenciones);
            actualizarResumen();
        } catch (SQLException e) {
            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error de base de datos",
                    "No se pudieron cargar las atenciones médicas desde MySQL.\nDetalle: " + e.getMessage()
            );
        }
    }

    @FXML
    private void handleNuevaAtencion() {
        abrirFormulario(null);
    }

    @FXML
    private void handleEditarAtencion() {
        AtencionMedica seleccionada = tablaAtenciones.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Selección requerida",
                    "Seleccione una atención de la tabla para editar."
            );
            return;
        }
        abrirFormulario(seleccionada);
    }

    private void abrirFormulario(AtencionMedica atencionAEditar) {
        try {
            URL fxmlUrl = getClass().getResource("/fxml/FormularioAtencion.fxml");
            if (fxmlUrl == null) {
                mostrarAlerta(
                        Alert.AlertType.ERROR,
                        "Archivo no encontrado",
                        "No se encontró /fxml/FormularioAtencion.fxml en src/main/resources/fxml/."
                );
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();

            FormularioAtencionController formController = loader.getController();
            formController.setRepository(repository);
            if (atencionAEditar != null) {
                formController.cargarAtencionParaEdicion(atencionAEditar);
            }

            Stage modalStage = new Stage();
            modalStage.setTitle(atencionAEditar == null
                    ? "MasSalud — Nueva Atención Médica"
                    : "MasSalud — Editar Atención " + atencionAEditar.getCodigoAtencion());
            modalStage.initModality(Modality.WINDOW_MODAL);
            modalStage.initOwner(tablaAtenciones.getScene().getWindow());
            modalStage.setMinWidth(660);
            modalStage.setMinHeight(560);
            modalStage.setScene(new Scene(root));
            modalStage.showAndWait();

            if (formController.isGuardadoExitoso()) {
                cargarAtenciones();
                AtencionMedica guardada = formController.getAtencionGuardada();
                if (guardada != null) {
                    tablaAtenciones.getSelectionModel().select(guardada);
                }
            }
        } catch (IOException e) {
            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error al abrir formulario",
                    "No se pudo cargar la ventana de formulario.\nDetalle: " + e.getMessage()
            );
        }
    }


    @FXML
    private void handleAvanzarEstado() {
        AtencionMedica seleccionada = tablaAtenciones.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Selección requerida",
                    "Seleccione una atención de la tabla para avanzar su estado."
            );
            return;
        }

        try {
            repository.avanzarEstadoAtencion(seleccionada.getCodigoAtencion());
            cargarAtenciones();
        } catch (ReglaNegocioException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Regla de negocio", e.getMessage());
        } catch (SQLException e) {
            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error de base de datos",
                    "No se pudo actualizar el estado de la atención.\nDetalle: " + e.getMessage()
            );
        }
    }

    @FXML
    private void handleEliminarAtencion() {
        AtencionMedica seleccionada = tablaAtenciones.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Selección requerida",
                    "Seleccione una atención de la tabla para eliminar."
            );
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Desea eliminar la atención " + seleccionada.getCodigoAtencion() + "?");
        confirmacion.setContentText(
                "Paciente: " + seleccionada.getPaciente().getNombreCompleto() +
                        "\nEsta acción eliminará el registro de forma permanente."
        );

        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
            try {
                repository.eliminarAtencion(seleccionada.getCodigoAtencion());
                cargarAtenciones();
            } catch (ReglaNegocioException e) {
                mostrarAlerta(Alert.AlertType.WARNING, "No se pudo eliminar", e.getMessage());
            } catch (SQLException e) {
                mostrarAlerta(
                        Alert.AlertType.ERROR,
                        "Error de base de datos",
                        "Ocurrió un error al eliminar la atención.\nDetalle: " + e.getMessage()
                );
            }
        }
    }

    @FXML
    private void handleRefrescar() {
        cargarAtenciones();
    }

    private void actualizarResumen() {
        lblResumen.setText("Atenciones visibles: " + listaFiltrada.size());
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}