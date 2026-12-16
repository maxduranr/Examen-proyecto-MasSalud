package cl.massalud.dao;

import cl.massalud.model.Paciente;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface PacienteDAO {

    boolean insertar(Paciente paciente) throws SQLException;

    boolean actualizar(Paciente paciente) throws SQLException;

    boolean eliminar(String rut) throws SQLException;

    Optional<Paciente> buscarPorRut(String rut) throws SQLException;

    List<Paciente> listarTodos() throws SQLException;

    boolean existePorRut(String rut) throws SQLException;
}