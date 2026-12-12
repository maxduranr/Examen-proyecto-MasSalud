package cl.massalud.controller;

import cl.massalud.model.AtencionMedica;
import cl.massalud.model.GestionableAgenda;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.format.DateTimeFormatter;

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

    @FXML
    public void initialize() {
        configurarColumnas();
        configurarFiltroDinamico();
        actualizarResumen();
    }

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getCodigoAtencion()));

        colFechaHora.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getFechaHora().format(FORMATO_FECHA)));

        colTipo.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getTipoAtencion()));

        colPaciente.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getPaciente().getNombreCompleto()));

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
                        || atencion.getPaciente().getNombreCompleto().toLowerCase().contains(filtro)
                        || atencion.getNombreProfesional().toLowerCase().contains(filtro)
                        || atencion.getEstado().toString().toLowerCase().contains(filtro)
                        || atencion.getTipoAtencion().toLowerCase().contains(filtro);
            });
            actualizarResumen();
        });
        tablaAtenciones.setItems(listaFiltrada);
    }

    @FXML
    private void handleNuevaAtencion() {
        mostrarInfo("Próximo paso", "Aquí se abrirá la ventana secundaria de registro (FormularioAtencion.fxml).");
    }

    @FXML
    private void handleAvanzarEstado() {
        mostrarInfo("Próximo paso", "Aquí conectaremos el avance de estado a través de AgendaRepository.");
    }

    @FXML
    private void handleEliminarAtencion() {
        mostrarInfo("Próximo paso", "Aquí conectaremos la eliminación en BD a través de AgendaRepository.");
    }

    @FXML
    private void handleRefrescar() {
        actualizarResumen();
    }

    private void actualizarResumen() {
        lblResumen.setText("Atenciones visibles: " + listaFiltrada.size());
    }

    private void mostrarInfo(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
