package org.hlanz.repository;

import org.hlanz.entity.Pastel;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicLong;


//NOTA: voy a ir comentando todo por que asi se me queda mejor.
public class PastelRepository {
    
    //PastelRepository es estatica para que solo se pueda tener una de ella (solo un sitio con la info de la bd)
    private static PastelRepository instance;

    //Lo que necesito para conectar a la bd.
    private String url;
    private String user;
    private String password;

    public Connection conn;

    //Constructor :D
    private PastelRepository(){
        cargarConfiguracion();
        inicializarConexion();
        crearTabla();
    }

    //nombre bastante selfexplanatory
    public void inicializarConexion(){
        try{
            conn = DriverManager.getConnection(url, user, password);
            System.out.println("Conexión a BD establecida.");
        }catch(SQLException e){
            e.printStackTrace();
        }
    }

    //TODO: Borrar esto de aqui abajo
    private Map<Long, Pastel> pasteles = new HashMap<>();
    private AtomicLong idGenerator = new AtomicLong(1);

    //Metodo para cargar todo desde resources.
    private void cargarConfiguracion() {
        Properties prop = new Properties();
        
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            
            prop.load(input);
            
            // Leer las propiedades
            url = prop.getProperty("db.url");
            user = prop.getProperty("db.user");
            password = prop.getProperty("db.password");
            
            // Verificar que todas las propiedades necesarias estén presentes
            if (url == null || user == null || password == null) {
                throw new RuntimeException("Faltan propiedades en config.properties");
            }
            
            System.out.println("Configuración cargada correctamente");
            System.out.println("URL: " + url);
            
        } catch (Exception e) {
            throw new RuntimeException("Error al cargar config.properties", e);
        }
    }

    //Aqui creo la tabla si no existe (para que la puedas probar en cualquier base de datos) que tengas ya creada
    private void crearTabla(){
        String crearTabla = "CREATE TABLE IF NOT EXISTS pastel (" +
            "id SERIAL PRIMARY KEY, " +
            "nombre VARCHAR(100) NOT NULL, " +
            "sabor VARCHAR(100) NOT NULL, " +
            "precio DECIMAL(10,2) NOT NULL, " +
            "porciones INTEGER NOT NULL)";

        try{
            Statement stmt = conn.createStatement();
            //Ojo con hacer executeQuery que no es lo mismo eso devuelve un resultSet pero el sql que escribi a lo sumo devuelve un bool
            stmt.execute(crearTabla);
        }catch(SQLException e){
            e.printStackTrace();
        }

    }

    //metodo para obtener la unica instancia del repo
    public static PastelRepository getInstance() {
        if (instance == null) {
            instance = new PastelRepository();
        }
        return instance;
    }

    //metodo para hacer post de un nuevo pastel
    public Pastel crear(Pastel p){
        String sql = "INSERT INTO pastel (nombre, sabor, precio, porciones) VALUES (?, ?, ?, ?)";


        try{
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            stmt.setString(1, p.getNombre());
            stmt.setString(2, p.getSabor());
            stmt.setDouble(3, p.getPrecio());
            stmt.setInt(4, p.getPorciones());

            stmt.executeUpdate();
            
            ResultSet id = stmt.getGeneratedKeys();

            id.next();

            //Lo mismo de antes sql es tonoto y los index empiezan en 1
            long pastelId = id.getLong(1);

            p.setId(pastelId);

            return p;


        }catch(SQLException e){
            e.printStackTrace();
        }
        
        return null;
    }

    //Metodo para obtener todo
    public List<Pastel> obtenerTodos(){
        List<Pastel> pasteles = new ArrayList<>();

        String sql = "SELECT * FROM pastel ORDER BY id";

        try{
            Statement stmt = conn.createStatement();

            ResultSet patelesBD = stmt.executeQuery(sql);

            //despues de estar un rato subiendo y bajando para ver en que orden las columnas vi que podia poner el nombre de cada una pero ya no iba a cambiarlo
            while(patelesBD.next()){
                Pastel p = new Pastel();
                p.setId(patelesBD.getLong(1));
                p.setNombre(patelesBD.getString(2)); 
                p.setSabor(patelesBD.getString(3)); 
                p.setPrecio(patelesBD.getDouble(4));
                p.setPorciones(patelesBD.getInt(5)); 

                pasteles.add(p);
            }
        }catch(SQLException e){
            e.printStackTrace();
        }
        
        return pasteles;
    }

    //metodo para obtener por id
    public Pastel obtenerPorId(Long id) {
        String sql = "SELECT * FROM pastel WHERE id = ?";
        Pastel pastel = null;
        
        try {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setLong(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                pastel = new Pastel();
                pastel.setId(rs.getLong("id"));
                pastel.setNombre(rs.getString("nombre"));
                pastel.setSabor(rs.getString("sabor"));
                pastel.setPrecio(rs.getDouble("precio"));
                pastel.setPorciones(rs.getInt("porciones"));
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return pastel;
    }

    public Pastel actualizar(Long id, Pastel pastel) {
        String sql = "UPDATE pastel SET nombre = ?, sabor = ?, precio = ?, porciones = ? WHERE id = ?";
        
        try {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, pastel.getNombre());
            stmt.setString(2, pastel.getSabor());
            stmt.setDouble(3, pastel.getPrecio());
            stmt.setInt(4, pastel.getPorciones());
            stmt.setLong(5, id);
            
            int filasActualizadas = stmt.executeUpdate();
            
            if (filasActualizadas > 0) {
                return pastel;
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return null;
    }

    public boolean eliminar(Long id) {
    String sql = "DELETE FROM pastel WHERE id = ?";
    
    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setLong(1, id);
        int filasEliminadas = stmt.executeUpdate();
        return filasEliminadas > 0;
        
    } catch (SQLException e) {
        e.printStackTrace();
    }
    
    return false;
}

    // private PastelRepository() {
    //     // Datos de ejemplo
    //     crear(new Pastel(null, "Tres Leches", "Vainilla", 25.50, 12));
    //     crear(new Pastel(null, "Selva Negra", "Chocolate", 30.00, 10));
    //     crear(new Pastel(null, "Red Velvet", "Chocolate Rojo", 28.75, 14));
    //     crear(new Pastel(null, "Zanahoria", "Especias", 22.00, 8));
    // }
    

    /*
        Vamos a simular una BBDD con este repository
    */
    // Singleton
    //TAREA: CAMBIAR ESTO POR JDBC Y POSTGRES
    // 

    

    // public List<Pastel> obtenerTodos() {
    //     return new ArrayList<>(pasteles.values());
    // }

    // public Pastel obtenerPorId(Long id) {
    //     return pasteles.get(id);
    // }

    // public Pastel crear(Pastel pastel) {
    //     Long id = idGenerator.getAndIncrement();
    //     pastel.setId(id);
    //     pasteles.put(id, pastel);
    //     return pastel;
    // }

    // public Pastel actualizar(Long id, Pastel pastel) {
    //     if (pasteles.containsKey(id)) {
    //         pastel.setId(id);
    //         pasteles.put(id, pastel);
    //         return pastel;
    //     }
    //     return null;
    // }

    // public boolean eliminar(Long id) {
    //     return pasteles.remove(id) != null;
    // }
}
