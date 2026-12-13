package cl.massalud.repository;

import cl.massalud.dao.AtencionMedicaDAO;
import cl.massalud.dao.PacienteDAO;
import cl.massalud.exception.ReglaNegocioException;
import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.EstadoAtencion;
import cl.massalud.model.AtencionMedica;
import cl.massalud.model.Paciente;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AgendaRepository {

    private final AtencionMedicaDAO atencionDAO;
    private final PacienteDAO pacienteDAO;
    private final List<AtencionMedica> cacheAtenciones;

    /**
     * Inyección de dependencias usando únicamente las interfaces DAO (IE 2.7.1 / IE 3.4.1).
     */
    public AgendaRepository(AtencionMedicaDAO atencionDAO, PacienteDAO pacienteDAO) {
        this.atencionDAO = Objects.requireNonNull(atencionDAO, "AtencionMedicaDAO no puede ser nulo.");
        this.pacienteDAO = Objects.requireNonNull(pacienteDAO, "PacienteDAO no puede ser nulo.");
        this.cacheAtenciones = new ArrayList<>();
    }

    // =========================================================================
    // OPERACIONES CRUD DE ATENCIONES MÉDICAS
    // =========================================================================

    public List<AtencionMedica> listarAtenciones() throws SQLException {
        List<AtencionMedica> desdeBD = atencionDAO.listarTodas();
        cacheAtenciones.clear();
        cacheAtenciones.addAll(desdeBD);
        return Collections.unmodifiableList(new ArrayList<>(cacheAtenciones));
    }

    public Optional<AtencionMedica> buscarAtencionPorCodigo(String codigoAtencion) throws SQLException {
        if (codigoAtencion == null || codigoAtencion.trim().isEmpty()) {
            return Optional.empty();
        }
        return atencionDAO.buscarPorCodigo(codigoAtencion.trim().toUpperCase());
    }

    public List<AtencionMedica> listarAtencionesPorPaciente(String rutPaciente) throws SQLException {
        if (rutPaciente == null || rutPaciente.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return atencionDAO.listarPorPaciente(rutPaciente.trim().toUpperCase());
    }

    /**
     * Registra una nueva atención médica. Si el paciente asociado aún no existe en BD,
     * lo registra automáticamente en el mismo flujo (RF1).
     */
    public void registrarAtencion(AtencionMedica atencion)
            throws SQLException, ReglaNegocioException, ValidacionAtencionException {
        if (atencion == null) {
            throw new ValidacionAtencionException("La atención médica no puede ser nula.");
        }

        if (atencionDAO.existePorCodigo(atencion.getCodigoAtencion())) {
            throw new ReglaNegocioException(
                    "Ya existe una atención registrada con el código " + atencion.getCodigoAtencion() + "."
            );
        }

        asegurarPacienteRegistrado(atencion.getPaciente());

        boolean insertada = atencionDAO.insertar(atencion);
        if (!insertada) {
            throw new ReglaNegocioException("No fue posible registrar la atención en la base de datos.");
        }

        cacheAtenciones.add(atencion);
    }

    /**
     * Actualiza los datos de una atención médica existente (RF4).
     */
    public void actualizarAtencion(AtencionMedica atencion)
            throws SQLException, ReglaNegocioException, ValidacionAtencionException {
        if (atencion == null) {
            throw new ValidacionAtencionException("La atención médica no puede ser nula.");
        }

        if (!atencionDAO.existePorCodigo(atencion.getCodigoAtencion())) {
            throw new ReglaNegocioException(
                    "No se encontró la atención con código " + atencion.getCodigoAtencion() + " para actualizar."
            );
        }

        asegurarPacienteRegistrado(atencion.getPaciente());

        boolean actualizada = atencionDAO.actualizar(atencion);
        if (!actualizada) {
            throw new ReglaNegocioException("No se pudo actualizar la atención en la base de datos.");
        }

        listarAtenciones();
    }

    /**
     * Avanza el estado de una atención siguiendo el orden definido en EstadoAtencion (C6)
     * y persiste el cambio en MySQL.
     */
    public void avanzarEstadoAtencion(String codigoAtencion) throws SQLException, ReglaNegocioException {
        if (codigoAtencion == null || codigoAtencion.trim().isEmpty()) {
            throw new ReglaNegocioException("Debe indicar el código de la atención.");
        }

        String codigoNormalizado = codigoAtencion.trim().toUpperCase();
        AtencionMedica atencion = atencionDAO.buscarPorCodigo(codigoNormalizado)
                .orElseThrow(() -> new ReglaNegocioException(
                        "No se encontró ninguna atención con el código " + codigoNormalizado + "."
                ));

        atencion.avanzarEstado();

        boolean actualizada = atencionDAO.actualizar(atencion);
        if (!actualizada) {
            throw new ReglaNegocioException("No se pudo guardar el nuevo estado en la base de datos.");
        }

        listarAtenciones();
    }

    /**
     * Elimina una atención médica por su código identificador (RF5).
     */
    public void eliminarAtencion(String codigoAtencion) throws SQLException, ReglaNegocioException {
        if (codigoAtencion == null || codigoAtencion.trim().isEmpty()) {
            throw new ReglaNegocioException("Debe indicar el código de la atención a eliminar.");
        }

        String codigoNormalizado = codigoAtencion.trim().toUpperCase();
        boolean eliminada = atencionDAO.eliminar(codigoNormalizado);
        if (!eliminada) {
            throw new ReglaNegocioException(
                    "No se encontró la atención con código " + codigoNormalizado + " para eliminar."
            );
        }

        cacheAtenciones.removeIf(a -> a.getCodigoAtencion().equals(codigoNormalizado));
    }

    // =========================================================================
    // MÉTODOS SOBRECARGADOS DE CONSULTA Y CÁLCULO POLIMÓRFICO (IE 1.2.1 / 1.5.1)
    // =========================================================================

    public List<AtencionMedica> filtrarAtenciones(EstadoAtencion estado) throws SQLException {
        List<AtencionMedica> todas = listarAtenciones();
        if (estado == null) {
            return todas;
        }

        List<AtencionMedica> resultado = new ArrayList<>();
        for (AtencionMedica atencion : todas) {
            if (atencion.getEstado() == estado) {
                resultado.add(atencion);
            }
        }
        return resultado;
    }

    public List<AtencionMedica> filtrarAtenciones(String criterio) throws SQLException {
        List<AtencionMedica> todas = listarAtenciones();
        if (criterio == null || criterio.trim().isEmpty()) {
            return todas;
        }

        String texto = criterio.trim().toLowerCase();
        List<AtencionMedica> resultado = new ArrayList<>();
        for (AtencionMedica atencion : todas) {
            boolean coincide = atencion.getCodigoAtencion().toLowerCase().contains(texto)
                    || atencion.getPaciente().getRut().toLowerCase().contains(texto)
                    || atencion.getPaciente().getNombreCompleto().toLowerCase().contains(texto)
                    || atencion.getNombreProfesional().toLowerCase().contains(texto);
            if (coincide) {
                resultado.add(atencion);
            }
        }
        return resultado;
    }

    public int calcularCostoTotalAgenda() throws SQLException {
        int total = 0;
        for (AtencionMedica atencion : listarAtenciones()) {
            total += atencion.calcularCostoTotal();
        }
        return total;
    }

    // =========================================================================
    // OPERACIONES DE PACIENTES
    // =========================================================================

    public List<Paciente> listarPacientes() throws SQLException {
        return pacienteDAO.listarTodos();
    }

    public Optional<Paciente> buscarPacientePorRut(String rut) throws SQLException {
        if (rut == null || rut.trim().isEmpty()) {
            return Optional.empty();
        }
        return pacienteDAO.buscarPorRut(rut.trim().toUpperCase());
    }

    public void registrarPaciente(Paciente paciente)
            throws SQLException, ReglaNegocioException, ValidacionAtencionException {
        if (paciente == null) {
            throw new ValidacionAtencionException("El paciente no puede ser nulo.");
        }
        if (pacienteDAO.existePorRut(paciente.getRut())) {
            throw new ReglaNegocioException("Ya existe un paciente registrado con el RUT " + paciente.getRut() + ".");
        }
        if (!pacienteDAO.insertar(paciente)) {
            throw new ReglaNegocioException("No fue posible registrar el paciente en la base de datos.");
        }
    }

    public void actualizarPaciente(Paciente paciente)
            throws SQLException, ReglaNegocioException, ValidacionAtencionException {
        if (paciente == null) {
            throw new ValidacionAtencionException("El paciente no puede ser nulo.");
        }
        if (!pacienteDAO.existePorRut(paciente.getRut())) {
            throw new ReglaNegocioException("No se encontró un paciente con el RUT " + paciente.getRut() + ".");
        }
        if (!pacienteDAO.actualizar(paciente)) {
            throw new ReglaNegocioException("No fue posible actualizar los datos del paciente.");
        }
    }

    private void asegurarPacienteRegistrado(Paciente paciente) throws SQLException, ReglaNegocioException {
        if (!pacienteDAO.existePorRut(paciente.getRut())) {
            boolean insertado = pacienteDAO.insertar(paciente);
            if (!insertado) {
                throw new ReglaNegocioException(
                        "No se pudo registrar automáticamente al paciente " + paciente.getRut() + "."
                );
            }
        }
    }
}