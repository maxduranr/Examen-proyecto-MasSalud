package cl.massalud.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class ConexionDB {

    private static final String URL =
            "jdbc:mysql://localhost:3306/massalud_db?useSSL=false&serverTimezone=America/Santiago&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = "MikaAcevedo958"; // Cambia por la contraseña de tu servidor MySQL local

    private ConexionDB() {
        // Evita instanciación directa; clase utilitaria de conexión
    }

    /**
     * Abre y retorna una nueva conexión hacia la base de datos massalud_db.
     */
    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Cierra de forma segura una conexión abierta.
     */
    public static void cerrarConexion(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.isClosed()) {
                    conn.close();
                }
            } catch (SQLException e) {
                System.err.println("Error al cerrar la conexión: " + e.getMessage());
            }
        }
    }

    /**
     * Sobrecarga para cerrar PreparedStatement y Connection en bloque finally.
     */
    public static void cerrarRecursos(PreparedStatement ps, Connection conn) {
        if (ps != null) {
            try {
                ps.close();
            } catch (SQLException e) {
                System.err.println("Error al cerrar PreparedStatement: " + e.getMessage());
            }
        }
        cerrarConexion(conn);
    }

    /**
     * Sobrecarga para cerrar ResultSet, PreparedStatement y Connection en bloque finally.
     */
    public static void cerrarRecursos(ResultSet rs, PreparedStatement ps, Connection conn) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                System.err.println("Error al cerrar ResultSet: " + e.getMessage());
            }
        }
        cerrarRecursos(ps, conn);
    }

    /**
     * Verifica rápidamente si la conexión a MySQL está operativa.
     */
    public static boolean probarConexion() {
        try (Connection conn = obtenerConexion()) {
            return conn != null && conn.isValid(2);
        } catch (SQLException e) {
            System.err.println("No se pudo conectar a MySQL: " + e.getMessage());
            return false;
        }
    }
}