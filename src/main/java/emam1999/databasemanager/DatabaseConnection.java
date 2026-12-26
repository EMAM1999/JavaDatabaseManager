package emam1999.databasemanager;

import emam1999.databasemanager.exceptions.ConnectionException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

       private Connection connection;

       private final String filePath;


       public DatabaseConnection(String filePath) {
              this.filePath = filePath;
       }


       public void startConnection() throws ConnectionException {
              if ( connection != null ) {
                     return;
              }
              try {
                     connection = DriverManager.getConnection("jdbc:sqlite:" + filePath);
                     connection.setAutoCommit(true);
                     try ( java.sql.Statement st = connection.createStatement() ) {
                            st.execute("PRAGMA foreign_keys = ON");
                     }
              } catch ( SQLException e ) {
                     throw new ConnectionException("Error establishing database connection: " + e.getMessage());
              }
       }


       public void setAutoCommit(boolean commit) throws ConnectionException {
              try {
                     checkConnection();
                     connection.setAutoCommit(commit);
              } catch ( SQLException ex ) {
                     throw new ConnectionException("Can't set auto commit, " + ex.getMessage());
              }
       }


       public void commit() throws ConnectionException {
              try {
                     connection.commit();
              } catch ( SQLException ex ) {
                     throw new ConnectionException("Can't set auto commit, " + ex.getMessage());
              }
       }


       public Connection getConnection() throws ConnectionException {
              checkConnection();
              return connection;
       }


       public void closeConnection() throws ConnectionException {
              if ( connection != null ) {
                     try {
                            connection.close();
                            connection = null;
                     } catch ( SQLException e ) {
                            throw new ConnectionException("Error closing connection: " + e.getMessage());
                     }
              }
       }


       public void runSqlFile(String sqlFilePath) throws ConnectionException {
              checkConnection();
              try {
                     Statement stmt = connection.createStatement();
                     // Read the entire SQL file into a string
                     String sql = new String(Files.readAllBytes(Paths.get(sqlFilePath)));
                     // Split by semicolon to handle multiple statements
                     String[] commands = sql.split(";");
                     for ( String command : commands ) {
                            command = command.trim();
                            if ( !command.isEmpty() ) {
                                   stmt.execute(command);
                                   System.out.println("Executed: " + command);
                            }
                     }
              } catch ( Exception e ) {
                     System.out.println("Error executing SQL file: " + e.getMessage());
              }
       }


       public void executeQueries(String... statements) throws ConnectionException {
              checkConnection();
              for ( String statement : statements ) {
                     try ( PreparedStatement stmt = connection.prepareStatement(statement) ) {
                            stmt.execute();
                     } catch ( SQLException e ) {
                            System.err.println("Error executing query: " + e.getMessage());
                     }
              }
       }

//    public void initSchema(String schemaResource) {
//        try {
//            InputStream in = getClass().getResourceAsStream(schemaResource);
//            if (in == null) {
//                throw new IllegalArgumentException("Schema file not found: " + schemaResource);
//            }
//
//            // Read the file into a single String (Java 8 compatible)
//            Scanner scanner = new Scanner(in, "UTF-8").useDelimiter("\\A");
//            String schema = scanner.hasNext() ? scanner.next() : "";
//            scanner.close();
//
//            // Execute schema (can contain multiple statements separated by ;)
//            for (String stmt : schema.split(";")) {
//                if (!stmt.trim().isEmpty()) {
//                    update(stmt, new ArrayList<Object>());
//                }
//            }
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to initialize schema", e);
//        }
//    }

       private void checkConnection() throws ConnectionException {
              if ( connection == null ) {
                     throw new ConnectionException("The Connection is not started, call \"startConnection(filePath)\" Method first");
              }
       }

}
