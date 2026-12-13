package cl.massalud.controller;

import cl.massalud.exception.ReglaNegocioException;
import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.CategoriaExamen;
import cl.massalud.exception.enums.EspecialidadConsulta;
import cl.massalud.exception.enums.ModalidadAtencion;
import cl.massalud.exception.enums.NivelComplejidad;
import cl.massalud.exception.enums.PrevisionSalud;
import cl.massalud.model.AtencionMedica;
import cl.massalud.model.ConsultaMedica;
import cl.massalud.model.ExamenClinico;
import cl.massalud.model.Paciente;
import cl.massalud.model.ProcedimientoAmbulatorio;
import cl.massalud.repository.AgendaRepository;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

public class FormularioAtencionController {

    private static final String TIPO_CONSULTA = "Consulta Médica";
    private static final String TIPO_EXAMEN = "Examen Clínico";
    private static final String TIPO_PROCEDIMIENTO = "Procedimiento Ambulatorio";
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter FORMATO_FECHA_MOSTRAR = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter FORMATO_FECHA_ENTRADA =
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final int ANIO_MINIMO = 2026;
    private static final int ANIO_MAXIMO = 2027;

    @FXML private Label lblTitulo;
    @FXML private Button btnGuardar;

    // Datos comunes
    @FXML private ComboBox<String> cmbTipoAtencion;
    @FXML private TextField txtCodigo;
    @FXML private DatePicker dpFecha;
    @FXML private TextField txtHora;
    @FXML private TextField txtDuracion;
    @FXML private TextField txtProfesional;
    @FXML private TextField txtMotivo;

    // Paneles y campos propios por tipo (RF6)
    @FXML private VBox panelConsulta;
    @FXML private ComboBox<EspecialidadConsulta> cmbEspecialidad;
    @FXML private ComboBox<ModalidadAtencion> cmbModalidad;

    @FXML private VBox panelExamen;
    @FXML private ComboBox<CategoriaExamen> cmbCategoriaExamen;
    @FXML private CheckBox chkRequiereAyuno;

    @FXML private VBox panelProcedimiento;
    @FXML private ComboBox<NivelComplejidad> cmbComplejidad;
    @FXML private TextField txtCantidadInsumos;

    // Paciente (RF1)
    @FXML private ToggleGroup grupoPaciente;
    @FXML private RadioButton rbPacienteExistente;
    @FXML private RadioButton rbNuevoPaciente;
    @FXML private ComboBox<Paciente> cmbPacienteExistente;
    @FXML private GridPane panelNuevoPaciente;
    @FXML private TextField txtRutPaciente;
    @FXML private TextField txtNombrePaciente;
    @FXML private TextField txtTelefonoPaciente;
    @FXML private ComboBox<PrevisionSalud> cmbPrevisionPaciente;

    private AgendaRepository repository;
    private AtencionMedica atencionEnEdicion;
    private AtencionMedica atencionGuardada;
    private boolean guardadoExitoso = false;
    private String ultimoTextoFechaInvalido;

    @FXML
    public void initialize() {
        cmbTipoAtencion.setItems(FXCollections.observableArrayList(
                TIPO_CONSULTA, TIPO_EXAMEN, TIPO_PROCEDIMIENTO
        ));
        cmbEspecialidad.setItems(FXCollections.observableArrayList(EspecialidadConsulta.values()));
        cmbModalidad.setItems(FXCollections.observableArrayList(ModalidadAtencion.values()));
        cmbCategoriaExamen.setItems(FXCollections.observableArrayList(CategoriaExamen.values()));
        cmbComplejidad.setItems(FXCollections.observableArrayList(NivelComplejidad.values()));
        cmbPrevisionPaciente.setItems(FXCollections.observableArrayList(PrevisionSalud.values()));

        configurarDatePicker();

        // Valores iniciales por defecto
        cmbTipoAtencion.setValue(TIPO_CONSULTA);
        dpFecha.setValue(LocalDate.now());
        txtHora.setText("09:00");
        txtDuracion.setText("30");

        cmbTipoAtencion.valueProperty().addListener((obs, anterior, nuevo) -> actualizarCamposPorTipo(nuevo));
        grupoPaciente.selectedToggleProperty().addListener((obs, anterior, nuevo) -> actualizarModoPaciente());

        actualizarCamposPorTipo(TIPO_CONSULTA);
        actualizarModoPaciente();
    }

    private void configurarDatePicker() {
        dpFecha.setPromptText("dd/MM/yyyy");
        dpFecha.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate fecha) {
                return (fecha == null) ? "" : FORMATO_FECHA_MOSTRAR.format(fecha);
            }

            @Override
            public LocalDate fromString(String texto) {
                if (texto == null || texto.trim().isEmpty()) {
                    ultimoTextoFechaInvalido = null;
                    return null;
                }
                LocalDate parsed = intentarParsearFecha(texto);
                if (parsed == null) {
                    ultimoTextoFechaInvalido = texto.trim();
                    return null;
                }
                ultimoTextoFechaInvalido = null;
                return parsed;
            }
        });

        dpFecha.valueProperty().addListener((obs, anterior, nuevaFecha) -> {
            if (nuevaFecha != null) {
                ultimoTextoFechaInvalido = null;
            }
        });
    }

    public void setRepository(AgendaRepository repository) {
        this.repository = repository;
        cargarPacientesExistentes();
    }

    /**
     * Precarga el formulario en modo edición, bloqueando el código y el tipo (C5 / RF4).
     */
    public void cargarAtencionParaEdicion(AtencionMedica atencion) {
        this.atencionEnEdicion = atencion;
        lblTitulo.setText("Editar Atención Médica — " + atencion.getCodigoAtencion());
        btnGuardar.setText("Guardar Cambios");

        cmbTipoAtencion.setValue(atencion.getTipoAtencion());
        cmbTipoAtencion.setDisable(true);

        txtCodigo.setText(atencion.getCodigoAtencion());
        txtCodigo.setDisable(true);

        dpFecha.setValue(atencion.getFechaHora().toLocalDate());
        txtHora.setText(atencion.getFechaHora().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        txtDuracion.setText(String.valueOf(atencion.getDuracionBaseMinutos()));
        txtProfesional.setText(atencion.getNombreProfesional());
        txtMotivo.setText(atencion.getMotivoConsulta());

        if (atencion instanceof ConsultaMedica consulta) {
            cmbEspecialidad.setValue(consulta.getEspecialidad());
            cmbModalidad.setValue(consulta.getModalidad());
        } else if (atencion instanceof ExamenClinico examen) {
            cmbCategoriaExamen.setValue(examen.getCategoria());
            chkRequiereAyuno.setSelected(examen.isRequiereAyuno());
        } else if (atencion instanceof ProcedimientoAmbulatorio procedimiento) {
            cmbComplejidad.setValue(procedimiento.getComplejidad());
            txtCantidadInsumos.setText(String.valueOf(procedimiento.getCantidadInsumos()));
        }

        rbPacienteExistente.setSelected(true);
        cmbPacienteExistente.getSelectionModel().select(atencion.getPaciente());
        actualizarCamposPorTipo(atencion.getTipoAtencion());
        actualizarModoPaciente();
    }

    public boolean isGuardadoExitoso() {
        return guardadoExitoso;
    }

    public AtencionMedica getAtencionGuardada() {
        return atencionGuardada;
    }

    private void cargarPacientesExistentes() {
        try {
            List<Paciente> pacientes = repository.listarPacientes();
            cmbPacienteExistente.setItems(FXCollections.observableArrayList(pacientes));
            if (pacientes.isEmpty()) {
                rbNuevoPaciente.setSelected(true);
            }
        } catch (SQLException e) {
            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error de base de datos",
                    "No se pudo cargar la lista de pacientes.\nDetalle: " + e.getMessage()
            );
        }
    }

    private void actualizarCamposPorTipo(String tipo) {
        boolean esConsulta = TIPO_CONSULTA.equals(tipo);
        boolean esExamen = TIPO_EXAMEN.equals(tipo);
        boolean esProcedimiento = TIPO_PROCEDIMIENTO.equals(tipo);

        panelConsulta.setDisable(!esConsulta);
        panelExamen.setDisable(!esExamen);
        panelProcedimiento.setDisable(!esProcedimiento);

        if (atencionEnEdicion == null) {
            if (esConsulta) {
                txtCodigo.setPromptText("Ej: CON-1025");
            } else if (esExamen) {
                txtCodigo.setPromptText("Ej: EXA-0483");
            } else if (esProcedimiento) {
                txtCodigo.setPromptText("Ej: PRO-3016");
            }
        }
    }

    private void actualizarModoPaciente() {
        boolean usarExistente = rbPacienteExistente.isSelected();
        cmbPacienteExistente.setDisable(!usarExistente);
        panelNuevoPaciente.setDisable(usarExistente);
    }

    @FXML
    private void handleGuardar() {
        try {
            Paciente paciente = resolverPaciente();
            AtencionMedica atencion = construirAtencion(paciente);

            if (atencionEnEdicion == null) {
                repository.registrarAtencion(atencion);
            } else {
                atencion.establecerEstadoDesdeBD(atencionEnEdicion.getEstado());
                repository.actualizarAtencion(atencion);
            }

            this.atencionGuardada = atencion;
            this.guardadoExitoso = true;
            cerrarVentana();

        } catch (ValidacionAtencionException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (ReglaNegocioException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Regla de negocio", e.getMessage());
        } catch (SQLException e) {
            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error de base de datos",
                    "No se pudo guardar la atención médica en MySQL.\nDetalle: " + e.getMessage()
            );
        }
    }

    @FXML
    private void handleCancelar() {
        cerrarVentana();
    }

    private Paciente resolverPaciente()
            throws ValidacionAtencionException, ReglaNegocioException, SQLException {
        if (rbPacienteExistente.isSelected()) {
            Paciente seleccionado = cmbPacienteExistente.getValue();
            if (seleccionado == null) {
                throw new ValidacionAtencionException("Debe seleccionar un paciente registrado o crear uno nuevo.");
            }
            return seleccionado;
        }

        Paciente nuevo = new Paciente(
                txtRutPaciente.getText(),
                txtNombrePaciente.getText(),
                txtTelefonoPaciente.getText(),
                cmbPrevisionPaciente.getValue()
        );

        if (repository.buscarPacientePorRut(nuevo.getRut()).isPresent()) {
            throw new ReglaNegocioException(
                    "Ya existe un paciente registrado con el RUT " + nuevo.getRut() +
                            ". Selecciónelo desde la lista de pacientes registrados."
            );
        }
        return nuevo;
    }

    private AtencionMedica construirAtencion(Paciente paciente) throws ValidacionAtencionException {
        String tipo = cmbTipoAtencion.getValue();
        if (tipo == null) {
            throw new ValidacionAtencionException("Debe seleccionar un tipo de atención.");
        }

        LocalDate fecha = parsearFecha();
        LocalTime hora = parsearHora(txtHora.getText());
        LocalDateTime fechaHora = LocalDateTime.of(fecha, hora);
        int duracionBase = parsearEntero(
                txtDuracion.getText(),
                "La duración base debe ser un número entero entre 15 y 180 minutos."
        );

        String codigo = txtCodigo.getText();
        String profesional = txtProfesional.getText();
        String motivo = txtMotivo.getText();

        return switch (tipo) {
            case TIPO_CONSULTA -> new ConsultaMedica(
                    codigo, fechaHora, duracionBase, profesional, motivo, paciente,
                    cmbEspecialidad.getValue(), cmbModalidad.getValue()
            );
            case TIPO_EXAMEN -> new ExamenClinico(
                    codigo, fechaHora, duracionBase, profesional, motivo, paciente,
                    cmbCategoriaExamen.getValue(), chkRequiereAyuno.isSelected()
            );
            case TIPO_PROCEDIMIENTO -> new ProcedimientoAmbulatorio(
                    codigo, fechaHora, duracionBase, profesional, motivo, paciente,
                    cmbComplejidad.getValue(),
                    parsearEntero(
                            txtCantidadInsumos.getText(),
                            "La cantidad de insumos debe ser un número entero entre 1 y 20."
                    )
            );
            default -> throw new ValidacionAtencionException("Tipo de atención no reconocido.");
        };
    }

    private LocalDate parsearFecha() throws ValidacionAtencionException {
        String textoEditor = dpFecha.getEditor().getText();
        if (textoEditor != null && !textoEditor.trim().isEmpty()) {
            LocalDate fecha = intentarParsearFecha(textoEditor);
            if (fecha == null) {
                ultimoTextoFechaInvalido = null;
                dpFecha.setValue(null);
                throw new ValidacionAtencionException(
                        "Fecha inválida ('" + textoEditor.trim() + "'). Use el formato dd/MM/yyyy con un año entre "
                                + ANIO_MINIMO + " y " + ANIO_MAXIMO + "."
                );
            }
            ultimoTextoFechaInvalido = null;
            dpFecha.setValue(fecha);
            return fecha;
        }

        if (ultimoTextoFechaInvalido != null) {
            String textoErroneo = ultimoTextoFechaInvalido;
            ultimoTextoFechaInvalido = null;
            throw new ValidacionAtencionException(
                    "Fecha inválida ('" + textoErroneo + "'). Use el formato dd/MM/yyyy con un año entre "
                            + ANIO_MINIMO + " y " + ANIO_MAXIMO + "."
            );
        }

        throw new ValidacionAtencionException("La fecha de la atención es obligatoria (formato dd/MM/yyyy).");
    }

    private LocalDate intentarParsearFecha(String texto) {
        String limpio = texto.trim().replace("-", "/");
        if (!limpio.matches("^\\d{1,2}/\\d{1,2}/\\d{4}$")) {
            return null;
        }
        try {
            LocalDate fecha = LocalDate.parse(limpio, FORMATO_FECHA_ENTRADA);
            if (fecha.getYear() < ANIO_MINIMO || fecha.getYear() > ANIO_MAXIMO) {
                return null;
            }
            return fecha;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private LocalTime parsearHora(String textoHora) throws ValidacionAtencionException {
        if (textoHora == null || textoHora.trim().isEmpty()) {
            throw new ValidacionAtencionException("La hora de la atención es obligatoria (formato HH:mm).");
        }
        try {
            return LocalTime.parse(textoHora.trim(), FORMATO_HORA);
        } catch (DateTimeParseException e) {
            throw new ValidacionAtencionException(
                    "Formato de hora inválido. Use HH:mm (ej. 09:30) dentro del horario 08:00 a 20:00."
            );
        }
    }

    private int parsearEntero(String texto, String mensajeError) throws ValidacionAtencionException {
        if (texto == null || texto.trim().isEmpty()) {
            throw new ValidacionAtencionException(mensajeError);
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new ValidacionAtencionException(mensajeError);
        }
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtCodigo.getScene().getWindow();
        stage.close();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}