import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/**
 * Copia los datos de la base local (SQL Server) a la base de Azure SQL.
 *
 * Origen: la conexión de src/main/resources/application.properties (ruta en args[0]).
 * Destino: variables de entorno DESTINO_URL, DESTINO_USER y DESTINO_PASSWORD.
 * Las tablas del destino ya existen (las crea Hibernate al iniciar la aplicación en Azure).
 * Por cada tabla común: vacía el destino y copia las columnas comunes, conservando los Id.
 * Ninguna credencial se muestra en pantalla.
 */
public class MigrarDatos {

    public static void main(String[] args) throws Exception {
        Properties p = new Properties();
        // args: application.properties y, si existe, application-local.properties (este gana)
        for (String ruta : args) {
            if (Files.exists(Path.of(ruta))) {
                try (var r = Files.newBufferedReader(Path.of(ruta))) { p.load(r); }
            }
        }
        String urlOrigen = valor(p, "spring.datasource.url");
        String usuarioOrigen = valor(p, "spring.datasource.username");
        String claveOrigen = valor(p, "spring.datasource.password");

        String urlDestino = System.getenv("DESTINO_URL");
        String usuarioDestino = System.getenv("DESTINO_USER");
        String claveDestino = System.getenv("DESTINO_PASSWORD");
        if (urlDestino == null || usuarioDestino == null || claveDestino == null) {
            throw new IllegalStateException("Faltan las variables DESTINO_URL, DESTINO_USER o DESTINO_PASSWORD");
        }

        try (Connection origen = DriverManager.getConnection(urlOrigen, usuarioOrigen, claveOrigen);
             Connection destino = conectarConReintentos(urlDestino, usuarioDestino, claveDestino)) {

            Set<String> tablasOrigen = tablas(origen);
            List<String> tablasDestino = new ArrayList<>(tablas(destino));
            Collections.sort(tablasDestino);

            System.out.println(" Tablas en la base local: " + tablasOrigen.size() + "  |  en Azure: " + tablasDestino.size());

            try (Statement st = destino.createStatement()) {
                for (String t : tablasDestino) st.execute("ALTER TABLE [" + t + "] NOCHECK CONSTRAINT ALL");
                for (String t : tablasDestino) st.execute("DELETE FROM [" + t + "]");
            }

            long total = 0;
            for (String t : tablasDestino) {
                if (!tablasOrigen.contains(t)) { System.out.println("  - " + t + ": no existe en la base local (se deja vacía)"); continue; }
                List<String> cols = columnasComunes(origen, destino, t);
                if (cols.isEmpty()) continue;
                long n = copiar(origen, destino, t, cols);
                total += n;
                System.out.println("  - " + t + ": " + n + " filas");
            }

            List<String> sinValidar = new ArrayList<>();
            try (Statement st = destino.createStatement()) {
                for (String t : tablasDestino) {
                    try { st.execute("ALTER TABLE [" + t + "] WITH CHECK CHECK CONSTRAINT ALL"); }
                    catch (SQLException e) { st.execute("ALTER TABLE [" + t + "] CHECK CONSTRAINT ALL"); sinValidar.add(t); }
                }
            }
            System.out.println(" Total copiado: " + total + " filas.");
            if (!sinValidar.isEmpty()) System.out.println(" Aviso: datos antiguos sin referencia en " + sinValidar + " (las reglas siguen activas para datos nuevos).");
        }
    }

    /** Lee una propiedad y resuelve "${VARIABLE:valor por defecto}" (variable de entorno o valor por defecto). */
    static String valor(Properties p, String clave) {
        String v = p.getProperty(clave);
        if (v != null && v.startsWith("${") && v.endsWith("}")) {
            String dentro = v.substring(2, v.length() - 1);
            int dosPuntos = dentro.indexOf(':');
            String variable = dosPuntos < 0 ? dentro : dentro.substring(0, dosPuntos);
            String porDefecto = dosPuntos < 0 ? null : dentro.substring(dosPuntos + 1);
            String entorno = System.getenv(variable);
            return entorno != null ? entorno : porDefecto;
        }
        return v;
    }

    static Connection conectarConReintentos(String url, String u, String c) throws Exception {
        SQLException ultimo = null;
        for (int i = 1; i <= 6; i++) {
            try { return DriverManager.getConnection(url, u, c); }
            catch (SQLException e) {
                ultimo = e;
                System.out.println(" La base de Azure se está activando (intento " + i + " de 6)...");
                Thread.sleep(20000);
            }
        }
        throw ultimo;
    }

    static Set<String> tablas(Connection c) throws SQLException {
        Set<String> r = new HashSet<>();
        try (ResultSet rs = c.createStatement().executeQuery(
                "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE='BASE TABLE' AND TABLE_SCHEMA='dbo'")) {
            while (rs.next()) r.add(rs.getString(1));
        }
        return r;
    }

    static List<String> columnas(Connection c, String t) throws SQLException {
        List<String> r = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT c.name FROM sys.columns c JOIN sys.types ty ON c.user_type_id = ty.user_type_id " +
                "WHERE c.object_id = OBJECT_ID(?) AND c.is_computed = 0 AND ty.name NOT IN ('timestamp','rowversion') ORDER BY c.column_id")) {
            ps.setString(1, "dbo." + t);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) r.add(rs.getString(1)); }
        }
        return r;
    }

    static List<String> columnasComunes(Connection o, Connection d, String t) throws SQLException {
        List<String> enDestino = columnas(d, t);
        Set<String> enOrigen = new HashSet<>();
        for (String x : columnas(o, t)) enOrigen.add(x.toLowerCase());
        List<String> r = new ArrayList<>();
        for (String x : enDestino) if (enOrigen.contains(x.toLowerCase())) r.add(x);
        return r;
    }

    static boolean tieneIdentidad(Connection c, String t) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT OBJECTPROPERTY(OBJECT_ID(?), 'TableHasIdentity')")) {
            ps.setString(1, "dbo." + t);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() && rs.getInt(1) == 1; }
        }
    }

    static long copiar(Connection o, Connection d, String t, List<String> cols) throws SQLException {
        String lista = "[" + String.join("],[", cols) + "]";
        String marcas = String.join(",", Collections.nCopies(cols.size(), "?"));
        boolean identidad = tieneIdentidad(d, t);
        long n = 0;
        d.setAutoCommit(false);
        try (Statement st = d.createStatement()) {
            if (identidad) st.execute("SET IDENTITY_INSERT [" + t + "] ON");
            try (Statement so = o.createStatement();
                 ResultSet rs = so.executeQuery("SELECT " + lista + " FROM [" + t + "]");
                 PreparedStatement ins = d.prepareStatement("INSERT INTO [" + t + "] (" + lista + ") VALUES (" + marcas + ")")) {
                while (rs.next()) {
                    for (int i = 1; i <= cols.size(); i++) ins.setObject(i, rs.getObject(i));
                    ins.addBatch();
                    if (++n % 500 == 0) ins.executeBatch();
                }
                ins.executeBatch();
            }
            if (identidad) st.execute("SET IDENTITY_INSERT [" + t + "] OFF");
            d.commit();
        } catch (SQLException e) {
            d.rollback();
            throw new SQLException("Error copiando la tabla " + t + ": " + e.getMessage(), e);
        } finally {
            d.setAutoCommit(true);
        }
        return n;
    }
}
