package cl.massalud.dao.impl;

import cl.massalud.dao.PacienteDAO;
import cl.massalud.db.ConexionDB;
import cl.massalud.exception.ValidacionAtencionException;
import cl.massalud.exception.enums.PrevisionSalud;
import cl.massalud.model.Paciente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PacienteDAOImpl implements PacienteDAO {

    private static final String SQL_INSERT =
            "INSERT INTO paciente (rut, nombre_completo, telefono, prevision) VALUES (?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE paciente SET nombre_completo = ?, telefono = ?, prevision = ? WHERE rut = ?";

    private static final String SQL_DELETE =
            "DELETE FROM paciente WHERE rut = ?";

    private static final String SQL_SELECT_BY_RUT =
            "SELECT rut, nombre_completo, telefono, prevision FROM paciente WHERE rut = ?";

    private static final String SQL_SELECT_ALL =
            "SELECT rut, nombre_completo, telefono, prevision FROM paciente ORDER BY nombre_completo ASC";

    private static final String SQL_EXISTS =
            "SELECT 1 FROM paciente WHERE rut = ?";

    @Override
    public boolean insertar(Paciente paciente) throws SQLException {
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT)) {

            ps.setString(1, paciente.getRut());
            ps.setString(2, paciente.getNombreCompleto());
            ps.setString(3, paciente.getTelefono());
            ps.setString(4, paciente.getPrevision().name());

            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean actualizar(Paciente paciente) throws SQLException {
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {

            ps.setString(1, paciente.getNombreCompleto());
            ps.setString(2, paciente.getTelefono());
            ps.setString(3, paciente.getPrevision().name());
            ps.setString(4, paciente.getRut());

            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean eliminar(String rut) throws SQLException {
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {

            ps.setString(1, rut);

            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Optional<Paciente> buscarPorRut(String rut) throws SQLException {
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_RUT)) {

            ps.setString(1, rut);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearPaciente(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Paciente> listarTodos() throws SQLException {
        List<Paciente> pacientes = new ArrayList<>();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                pacientes.add(mapearPaciente(rs));
            }
        }
        return pacientes;
    }

    @Override
    public boolean existePorRut(String rut) throws SQLException {
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_EXISTS)) {

            ps.setString(1, rut);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Paciente mapearPaciente(ResultSet rs) throws SQLException {
        try {
            String rut = rs.getString("rut");
            String nombreCompleto = rs.getString("nombre_completo");
            String telefono = rs.getString("telefono");
            PrevisionSalud prevision = PrevisionSalud.valueOf(rs.getString("prevision"));

            return new Paciente(rut, nombreCompleto, telefono, prevision);
        } catch (ValidacionAtencionException | IllegalArgumentException e) {
            throw new SQLException("Error al reconstruir el paciente desde la base de datos: " + e.getMessage(), e);
        }
    }
}