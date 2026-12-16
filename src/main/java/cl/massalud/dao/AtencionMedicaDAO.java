package cl.massalud.dao;

import cl.massalud.model.AtencionMedica;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface AtencionMedicaDAO {

    boolean insertar(AtencionMedica atencion) throws SQLException;

    boolean actualizar(AtencionMedica atencion) throws SQLException;

    boolean eliminar(String codigoAtencion) throws SQLException;

    Optional<AtencionMedica> buscarPorCodigo(String codigoAtencion) throws SQLException;

    List<AtencionMedica> listarTodas() throws SQLException;

    List<AtencionMedica> listarPorPaciente(String rutPaciente) throws SQLException;

    boolean existePorCodigo(String codigoAtencion) throws SQLException;
}