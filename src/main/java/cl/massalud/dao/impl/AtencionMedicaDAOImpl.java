package cl.massalud.dao.impl;

import cl.massalud.dao.AtencionMedicaDAO;
import cl.massalud.db.ConexionDB;
import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.CategoriaExamen;
import cl.massalud.exception.enums.EspecialidadConsulta;
import cl.massalud.exception.enums.EstadoAtencion;
import cl.massalud.exception.enums.ModalidadAtencion;
import cl.massalud.exception.enums.NivelComplejidad;
import cl.massalud.exception.enums.PrevisionSalud;
import cl.massalud.model.AtencionMedica;
import cl.massalud.model.ConsultaMedica;
import cl.massalud.model.ExamenClinico;
import cl.massalud.model.Paciente;
import cl.massalud.model.ProcedimientoAmbulatorio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AtencionMedicaDAOImpl implements AtencionMedicaDAO {

    private static final String TIPO_CONSULTA = "CONSULTA_MEDICA";
    private static final String TIPO_EXAMEN = "EXAMEN_CLINICO";
    private static final String TIPO_PROCEDIMIENTO = "PROCEDIMIENTO_AMBULATORIO";

    private static final String SQL_INSERT_BASE =
            "INSERT INTO atencion_medica " +
                    "(codigo_atencion, tipo_atencion, fecha_hora, duracion_base_minutos, " +
                    "nombre_profesional, motivo_consulta, estado, paciente_rut) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_INSERT_CONSULTA =
            "INSERT INTO consulta_medica (codigo_atencion, especialidad, modalidad) VALUES (?, ?, ?)";

    private static final String SQL_INSERT_EXAMEN =
            "INSERT INTO examen_clinico (codigo_atencion, categoria, requiere_ayuno) VALUES (?, ?, ?)";

    private static final String SQL_INSERT_PROCEDIMIENTO =
            "INSERT INTO procedimiento_ambulatorio (codigo_atencion, complejidad, cantidad_insumos) VALUES (?, ?, ?)";

    private static final String SQL_UPDATE_BASE =
            "UPDATE atencion_medica SET fecha_hora = ?, duracion_base_minutos = ?, " +
                    "nombre_profesional = ?, motivo_consulta = ?, estado = ?, paciente_rut = ? " +
                    "WHERE codigo_atencion = ?";

    private static final String SQL_UPDATE_CONSULTA =
            "UPDATE consulta_medica SET especialidad = ?, modalidad = ? WHERE codigo_atencion = ?";

    private static final String SQL_UPDATE_EXAMEN =
            "UPDATE examen_clinico SET categoria = ?, requiere_ayuno = ? WHERE codigo_atencion = ?";

    private static final String SQL_UPDATE_PROCEDIMIENTO =
            "UPDATE procedimiento_ambulatorio SET complejidad = ?, cantidad_insumos = ? WHERE codigo_atencion = ?";

    private static final String SQL_DELETE =
            "DELETE FROM atencion_medica WHERE codigo_atencion = ?";

    private static final String SQL_EXISTS =
            "SELECT 1 FROM atencion_medica WHERE codigo_atencion = ?";

    private static final String SQL_SELECT_BASE =
            "SELECT a.codigo_atencion, a.tipo_atencion, a.fecha_hora, a.duracion_base_minutos, " +
                    "a.nombre_profesional, a.motivo_consulta, a.estado, " +
                    "p.rut, p.nombre_completo, p.telefono, p.prevision, " +
                    "c.especialidad, c.modalidad, " +
                    "e.categoria, e.requiere_ayuno, " +
                    "pr.complejidad, pr.cantidad_insumos " +
                    "FROM atencion_medica a " +
                    "INNER JOIN paciente p ON a.paciente_rut = p.rut " +
                    "LEFT JOIN consulta_medica c ON a.codigo_atencion = c.codigo_atencion " +
                    "LEFT JOIN examen_clinico e ON a.codigo_atencion = e.codigo_atencion " +
                    "LEFT JOIN procedimiento_ambulatorio pr ON a.codigo_atencion = pr.codigo_atencion ";

    private static final String SQL_SELECT_BY_CODIGO =
            SQL_SELECT_BASE + "WHERE a.codigo_atencion = ?";

    private static final String SQL_SELECT_ALL =
            SQL_SELECT_BASE + "ORDER BY a.fecha_hora ASC";

    private static final String SQL_SELECT_BY_PACIENTE =
            SQL_SELECT_BASE + "WHERE a.paciente_rut = ? ORDER BY a.fecha_hora ASC";

    @Override
    public boolean insertar(AtencionMedica atencion) throws SQLException {
        Connection conn = null;
        try {
            conn = ConexionDB.obtenerConexion();
            conn.setAutoCommit(false);

            int filasBase;
            try (PreparedStatement psBase = conn.prepareStatement(SQL_INSERT_BASE)) {
                psBase.setString(1, atencion.getCodigoAtencion());
                psBase.setString(2, obtenerTipoBD(atencion));
                psBase.setTimestamp(3, Timestamp.valueOf(atencion.getFechaHora()));
                psBase.setInt(4, atencion.getDuracionBaseMinutos());
                psBase.setString(5, atencion.getNombreProfesional());
                psBase.setString(6, atencion.getMotivoConsulta());
                psBase.setString(7, atencion.getEstado().name());
                psBase.setString(8, atencion.getPaciente().getRut());
                filasBase = psBase.executeUpdate();
            }

            int filasSubtipo = insertarSubtipo(conn, atencion);

            if (filasBase > 0 && filasSubtipo > 0) {
                conn.commit();
                return true;
            }
            conn.rollback();
            return false;

        } catch (SQLException e) {
            hacerRollbackSeguro(conn);
            throw e;
        } finally {
            restaurarYCerrar(conn);
        }
    }

    @Override
    public boolean actualizar(AtencionMedica atencion) throws SQLException {
        Connection conn = null;
        try {
            conn = ConexionDB.obtenerConexion();
            conn.setAutoCommit(false);

            int filasBase;
            try (PreparedStatement psBase = conn.prepareStatement(SQL_UPDATE_BASE)) {
                psBase.setTimestamp(1, Timestamp.valueOf(atencion.getFechaHora()));
                psBase.setInt(2, atencion.getDuracionBaseMinutos());
                psBase.setString(3, atencion.getNombreProfesional());
                psBase.setString(4, atencion.getMotivoConsulta());
                psBase.setString(5, atencion.getEstado().name());
                psBase.setString(6, atencion.getPaciente().getRut());
                psBase.setString(7, atencion.getCodigoAtencion());
                filasBase = psBase.executeUpdate();
            }

            int filasSubtipo = actualizarSubtipo(conn, atencion);

            if (filasBase > 0 && filasSubtipo > 0) {
                conn.commit();
                return true;
            }
            conn.rollback();
            return false;

        } catch (SQLException e) {
            hacerRollbackSeguro(conn);
            throw e;
        } finally {
            restaurarYCerrar(conn);
        }
    }

    @Override
    public boolean eliminar(String codigoAtencion) throws SQLException {
        // Las tablas hijas tienen ON DELETE CASCADE, por lo que basta eliminar el supertipo
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {

            ps.setString(1, codigoAtencion);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Optional<AtencionMedica> buscarPorCodigo(String codigoAtencion) throws SQLException {
        Map<String, Paciente> cachePacientes = new HashMap<>();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_CODIGO)) {

            ps.setString(1, codigoAtencion);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearAtencion(rs, cachePacientes));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<AtencionMedica> listarTodas() throws SQLException {
        List<AtencionMedica> atenciones = new ArrayList<>();
        Map<String, Paciente> cachePacientes = new HashMap<>();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                atenciones.add(mapearAtencion(rs, cachePacientes));
            }
        }
        return atenciones;
    }

    @Override
    public List<AtencionMedica> listarPorPaciente(String rutPaciente) throws SQLException {
        List<AtencionMedica> atenciones = new ArrayList<>();
        Map<String, Paciente> cachePacientes = new HashMap<>();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_PACIENTE)) {

            ps.setString(1, rutPaciente);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    atenciones.add(mapearAtencion(rs, cachePacientes));
                }
            }
        }
        return atenciones;
    }

    @Override
    public boolean existePorCodigo(String codigoAtencion) throws SQLException {
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_EXISTS)) {

            ps.setString(1, codigoAtencion);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String obtenerTipoBD(AtencionMedica atencion) throws SQLException {
        if (atencion instanceof ConsultaMedica) {
            return TIPO_CONSULTA;
        }
        if (atencion instanceof ExamenClinico) {
            return TIPO_EXAMEN;
        }
        if (atencion instanceof ProcedimientoAmbulatorio) {
            return TIPO_PROCEDIMIENTO;
        }
        throw new SQLException("Subtipo de atención médica no soportado: " + atencion.getClass().getSimpleName());
    }

    private int insertarSubtipo(Connection conn, AtencionMedica atencion) throws SQLException {
        if (atencion instanceof ConsultaMedica consulta) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_CONSULTA)) {
                ps.setString(1, consulta.getCodigoAtencion());
                ps.setString(2, consulta.getEspecialidad().name());
                ps.setString(3, consulta.getModalidad().name());
                return ps.executeUpdate();
            }
        } else if (atencion instanceof ExamenClinico examen) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_EXAMEN)) {
                ps.setString(1, examen.getCodigoAtencion());
                ps.setString(2, examen.getCategoria().name());
                ps.setBoolean(3, examen.isRequiereAyuno());
                return ps.executeUpdate();
            }
        } else if (atencion instanceof ProcedimientoAmbulatorio procedimiento) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_PROCEDIMIENTO)) {
                ps.setString(1, procedimiento.getCodigoAtencion());
                ps.setString(2, procedimiento.getComplejidad().name());
                ps.setInt(3, procedimiento.getCantidadInsumos());
                return ps.executeUpdate();
            }
        }
        throw new SQLException("Subtipo de atención médica no soportado al insertar.");
    }

    private int actualizarSubtipo(Connection conn, AtencionMedica atencion) throws SQLException {
        if (atencion instanceof ConsultaMedica consulta) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_CONSULTA)) {
                ps.setString(1, consulta.getEspecialidad().name());
                ps.setString(2, consulta.getModalidad().name());
                ps.setString(3, consulta.getCodigoAtencion());
                return ps.executeUpdate();
            }
        } else if (atencion instanceof ExamenClinico examen) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_EXAMEN)) {
                ps.setString(1, examen.getCategoria().name());
                ps.setBoolean(2, examen.isRequiereAyuno());
                ps.setString(3, examen.getCodigoAtencion());
                return ps.executeUpdate();
            }
        } else if (atencion instanceof ProcedimientoAmbulatorio procedimiento) {
            try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_PROCEDIMIENTO)) {
                ps.setString(1, procedimiento.getComplejidad().name());
                ps.setInt(2, procedimiento.getCantidadInsumos());
                ps.setString(3, procedimiento.getCodigoAtencion());
                return ps.executeUpdate();
            }
        }
        throw new SQLException("Subtipo de atención médica no soportado al actualizar.");
    }

    private AtencionMedica mapearAtencion(ResultSet rs, Map<String, Paciente> cachePacientes) throws SQLException {
        try {
            String rut = rs.getString("rut");
            Paciente paciente = cachePacientes.get(rut);
            if (paciente == null) {
                paciente = new Paciente(
                        rut,
                        rs.getString("nombre_completo"),
                        rs.getString("telefono"),
                        PrevisionSalud.valueOf(rs.getString("prevision"))
                );
                cachePacientes.put(rut, paciente);
            }

            String codigo = rs.getString("codigo_atencion");
            String tipo = rs.getString("tipo_atencion");
            LocalDateTime fechaHora = rs.getTimestamp("fecha_hora").toLocalDateTime();
            int duracionBase = rs.getInt("duracion_base_minutos");
            String profesional = rs.getString("nombre_profesional");
            String motivo = rs.getString("motivo_consulta");
            EstadoAtencion estado = EstadoAtencion.valueOf(rs.getString("estado"));

            AtencionMedica atencion = switch (tipo) {
                case TIPO_CONSULTA -> new ConsultaMedica(
                        codigo, fechaHora, duracionBase, profesional, motivo, paciente,
                        EspecialidadConsulta.valueOf(rs.getString("especialidad")),
                        ModalidadAtencion.valueOf(rs.getString("modalidad"))
                );
                case TIPO_EXAMEN -> new ExamenClinico(
                        codigo, fechaHora, duracionBase, profesional, motivo, paciente,
                        CategoriaExamen.valueOf(rs.getString("categoria")),
                        rs.getBoolean("requiere_ayuno")
                );
                case TIPO_PROCEDIMIENTO -> new ProcedimientoAmbulatorio(
                        codigo, fechaHora, duracionBase, profesional, motivo, paciente,
                        NivelComplejidad.valueOf(rs.getString("complejidad")),
                        rs.getInt("cantidad_insumos")
                );
                default -> throw new SQLException("Tipo de atención desconocido en base de datos: " + tipo);
            };

            atencion.establecerEstadoDesdeBD(estado);
            return atencion;

        } catch (ValidacionAtencionException | IllegalArgumentException e) {
            throw new SQLException("Error al reconstruir la atención médica desde BD: " + e.getMessage(), e);
        }
    }

    private void hacerRollbackSeguro(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                System.err.println("Error al revertir la transacción: " + ex.getMessage());
            }
        }
    }

    private void restaurarYCerrar(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ex) {
                System.err.println("Error al restaurar autoCommit: " + ex.getMessage());
            }
            ConexionDB.cerrarConexion(conn);
        }
    }
}