package org.hlanz.repository;

import org.hlanz.entity.Pastel;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PastelRepository {
    private static PastelRepository instance;
    private Connection connection;

    private static final String URL = "jdbc:postgresql://localhost:5433/Pasteles";
    private static final String USER = "postgres";
    private static final String PASSWORD = "DiosPutaContrasenaDeLosCojones";

    private PastelRepository() {
        try {
            // no tengo ni idea de por que soy al unico pringado de la clase que no le funciona y tiene que poner ruta (package en realidad) que le hace falta que especifique clase tiene que sacar de las jar de dentro de la carpeta de tomcat pero me he visto forzado a hacerlo
            Class.forName("org.postgresql.Driver");
            connection = DriverManager.getConnection(URL, USER, PASSWORD);

            inicializarBaseDatos();
        } catch (ClassNotFoundException | SQLException e) {
            throw new RuntimeException("Error al conectar a la base de datos:"+ e.getStackTrace().toString());
        }
    }

    public static PastelRepository getInstance() {
        if (instance == null) {
            instance = new PastelRepository();
        }
        return instance;
    }

    //Sip hace lo que dice el nombre (si no existe la base de datos)
    private void inicializarBaseDatos() {
        try {
            String createTableSQL = """
                CREATE TABLE IF NOT EXISTS pastel (
                    id SERIAL PRIMARY KEY,
                    nombre VARCHAR(100) NOT NULL,
                    sabor VARCHAR(100),
                    precio DECIMAL(10,2) NOT NULL,
                    porciones INT NOT NULL
                )
            """;

            try (Statement stmt = connection.createStatement()) {
                stmt.execute(createTableSQL);

                // Verificar si la tabla está vacía
                ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM pastel");
                if (rs.next() && rs.getInt(1) == 0) {
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al inicializar la base de datos", e);
        }
    }

    private Connection getConnection() throws SQLException {
        // Si la conexión está cerrada, crear una nueva
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
        }
        return connection;
    }

    public List<Pastel> obtenerTodos() {
        List<Pastel> pasteles = new ArrayList<>();

        try {
            Connection conn = getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT id, nombre, sabor, precio, porciones FROM pastel ORDER BY id");

            while (rs.next()) {
                Pastel pastel = new Pastel(
                        rs.getLong("id"),
                        rs.getString("nombre"),
                        rs.getString("sabor"),
                        rs.getDouble("precio"),
                        rs.getInt("porciones")
                );
                pasteles.add(pastel);
            }

            rs.close();
            stmt.close();
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener pasteles", e);
        }

        return pasteles;
    }

    public Pastel obtenerPorId(Long id) {
        try {
            Connection conn = getConnection();
            PreparedStatement pstmt = conn.prepareStatement(
                    "SELECT id, nombre, sabor, precio, porciones FROM pastel WHERE id = ?"
            );
            pstmt.setLong(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                Pastel pastel = new Pastel(
                        rs.getLong("id"),
                        rs.getString("nombre"),
                        rs.getString("sabor"),
                        rs.getDouble("precio"),
                        rs.getInt("porciones")
                );
                rs.close();
                pstmt.close();
                return pastel;
            }
            rs.close();
            pstmt.close();
        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener pastel por ID: " + id, e);
        }

        return null;
    }

    public Pastel crear(Pastel pastel) {
        try {
            Connection conn = getConnection();
            PreparedStatement pstmt = conn.prepareStatement(
                    "INSERT INTO pastel (nombre, sabor, precio, porciones) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );

            pstmt.setString(1, pastel.getNombre());
            pstmt.setString(2, pastel.getSabor());
            pstmt.setDouble(3, pastel.getPrecio());
            pstmt.setInt(4, pastel.getPorciones());

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                ResultSet generatedKeys = pstmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    Long nuevoId = generatedKeys.getLong(1);
                    pastel.setId(nuevoId);
                }
                generatedKeys.close();
            }

            pstmt.close();
            return pastel;
        } catch (SQLException e) {
            throw new RuntimeException("Error al crear pastel", e);
        }
    }

    public Pastel actualizar(Long id, Pastel pastel) {
        try {
            Connection conn = getConnection();
            PreparedStatement pstmt = conn.prepareStatement(
                    "UPDATE pastel SET nombre = ?, sabor = ?, precio = ?, porciones = ? WHERE id = ?"
            );

            pstmt.setString(1, pastel.getNombre());
            pstmt.setString(2, pastel.getSabor());
            pstmt.setDouble(3, pastel.getPrecio());
            pstmt.setInt(4, pastel.getPorciones());
            pstmt.setLong(5, id);

            int filasActualizadas = pstmt.executeUpdate();
            pstmt.close();

            if (filasActualizadas > 0) {
                pastel.setId(id);
                return pastel;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar pastel con ID: " + id, e);
        }

        return null;
    }

    public boolean eliminar(Long id) {
        try {
            Connection conn = getConnection();
            PreparedStatement pstmt = conn.prepareStatement(
                    "DELETE FROM pastel WHERE id = ?"
            );
            pstmt.setLong(1, id);

            int filasEliminadas = pstmt.executeUpdate();
            pstmt.close();

            return filasEliminadas > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar pastel con ID: " + id, e);
        }
    }
}