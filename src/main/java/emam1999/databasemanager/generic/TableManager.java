package emam1999.databasemanager.generic;

import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.annotations.DbForeignKey;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 Manages database table creation and schema updates.
 */
public class TableManager {

       private final Map<Class<?> , Boolean> tablesCreated = new ConcurrentHashMap<>();
       private final List<String> creationOrder = new ArrayList<>();

       private final Connection connection;


       public TableManager(Connection connection) {
              this.connection = connection;
       }


       /**
        Creates all tables for the given entity classes in proper order.
        Uses topological sorting based on foreign key dependencies.

        @param entityClasses
        */
       public void createAllTables(Class<? extends BaseEntity>... entityClasses) {
              // Build dependency graph
              Map<Class<? extends BaseEntity> , List<Class<? extends BaseEntity>>> dependencyGraph
                      = new HashMap<>();
              Map<Class<? extends BaseEntity> , List<Class<? extends BaseEntity>>> reverseGraph
                      = new HashMap<>();

              // Initialize graphs
              for ( Class<? extends BaseEntity> entity : entityClasses ) {
                     dependencyGraph.put(entity , new ArrayList<>());
                     reverseGraph.put(entity , new ArrayList<>());
              }

              // Build edges based on foreign keys
              for ( Class<? extends BaseEntity> entity : entityClasses ) {
                     List<Field> fields = getAllFields(entity);
                     for ( Field field : fields ) {
                            DbForeignKey foreignKey = field.getAnnotation(DbForeignKey.class);
                            if ( foreignKey != null ) {
                                   Class<?> referencedClass = foreignKey.references();
                                   if ( BaseEntity.class.isAssignableFrom(referencedClass) ) {
                                          @SuppressWarnings("unchecked")
                                          Class<? extends BaseEntity> referencedEntity
                                                  = (Class<? extends BaseEntity>) referencedClass;

                                          if ( dependencyGraph.containsKey(referencedEntity) ) {
                                                 // entity depends on referencedEntity
                                                 dependencyGraph.get(entity).add(referencedEntity);
                                                 reverseGraph.get(referencedEntity).add(entity);
                                          }
                                   }
                            }
                     }
              }

              // Topological sort using Kahn's algorithm
              List<Class<? extends BaseEntity>> sortedEntities = new ArrayList<>();

              // Calculate in-degree
              Map<Class<? extends BaseEntity> , Integer> inDegree = new HashMap<>();
              for ( Class<? extends BaseEntity> entity : entityClasses ) {
                     inDegree.put(entity , dependencyGraph.get(entity).size());
              }

              // Find entities with no dependencies
              Queue<Class<? extends BaseEntity>> queue = new LinkedList<>();
              for ( Class<? extends BaseEntity> entity : entityClasses ) {
                     if ( inDegree.get(entity) == 0 ) {
                            queue.offer(entity);
                     }
              }

              // Process queue
              while ( !queue.isEmpty() ) {
                     Class<? extends BaseEntity> current = queue.poll();
                     sortedEntities.add(current);

                     // Reduce in-degree of neighbors
                     for ( Class<? extends BaseEntity> neighbor : reverseGraph.get(current) ) {
                            inDegree.put(neighbor , inDegree.get(neighbor) - 1);
                            if ( inDegree.get(neighbor) == 0 ) {
                                   queue.offer(neighbor);
                            }
                     }
              }

              // Check for cycles
              if ( sortedEntities.size() != entityClasses.length ) {
                     System.err.println("Warning: Circular dependency detected in entity graph!");
                     // Fallback: create in given order
                     sortedEntities = Arrays.asList(entityClasses);
              }

              // Create tables in topological order
              for ( Class<? extends BaseEntity> entity : sortedEntities ) {
                     createTableForEntity(entity , false); // Don't check dependencies recursively
              }

              System.out.println("Tables created in order: "
                      + sortedEntities.stream().map(Class::getSimpleName).collect(Collectors.joining(", ")));
       }


       /**
        Creates table for a single entity.
        */
       public <T extends BaseEntity> boolean createTableForEntity(Class<T> entityClass) {
              return createTableForEntity(entityClass , true);
       }


       private <T extends BaseEntity> boolean createTableForEntity(
               Class<T> entityClass , boolean checkDependencies) {

              if ( tablesCreated.containsKey(entityClass) ) {
                     return tablesCreated.get(entityClass);
              }

              try {
                     GenericRepository<T> repository = new GenericRepository<>(connection , entityClass);
                     if ( checkDependencies ) {
                            // Check for foreign key dependencies
                            checkAndCreateDependencies(entityClass);
                     }
                     System.out.println(repository.tableName);
                     boolean created = repository.createTableIfNotExists();
                     tablesCreated.put(entityClass , created);

                     if ( created ) {
                            creationOrder.add(entityClass.getSimpleName());
                     }

                     return created;
              } catch ( Exception e ) {
                     System.err.println("Failed to create table for " + entityClass.getSimpleName() + ": " + e.getMessage());
                     tablesCreated.put(entityClass , false);
                     return false;
              }
       }


       /**
        Checks and creates tables that this entity depends on (foreign keys).
        */
       private void checkAndCreateDependencies(Class<?> entityClass) {
              // Scan all fields for @DbForeignKey annotations
              List<Class<?>> dependencies = new ArrayList<>();

              // Get all fields including inherited ones
              List<Field> allFields = getAllFields(entityClass);

              for ( Field field : allFields ) {
                     DbForeignKey foreignKey = field.getAnnotation(DbForeignKey.class);
                     if ( foreignKey != null ) {
                            Class<?> referencedClass = foreignKey.references();
                            if ( !referencedClass.equals(entityClass)
                                    && // Avoid self-reference
                                    !dependencies.contains(referencedClass) ) {
                                   dependencies.add(referencedClass);
                            }
                     }
              }

              // Also check for fields with names that suggest foreign keys (convention over configuration)
              allFields
                      .stream()
                      .map((field) -> field.getName().toLowerCase())
                      .filter((fieldName) -> (fieldName.endsWith("Id") || fieldName.endsWith("id") || fieldName.endsWith("_id")))
                      .map((fieldName) -> inferReferencedClass(fieldName , entityClass))
                      .filter((referencedClass) -> (referencedClass != null
                      && !referencedClass.equals(entityClass)
                      && !dependencies.contains(referencedClass))).forEachOrdered((referencedClass) -> {
                     dependencies.add(referencedClass);
              }); // Check for common foreign key naming patterns
              // Try to infer the referenced class

              // Create dependency tables recursively
              dependencies
                      .stream()
                      .filter((dependency) -> (BaseEntity.class.isAssignableFrom(dependency)))
                      .map((dependency) -> (Class<? extends BaseEntity>) dependency)
                      .filter((dependencyEntity) -> (!tablesCreated.containsKey(dependencyEntity)))
                      .forEachOrdered((dependencyEntity) -> {
                             createTableForEntity(dependencyEntity , true);
                      });
       }


       /**
        Gets all fields from a class and its superclasses.
        */
       private List<Field> getAllFields(Class<?> clazz) {
              List<Field> fields = new ArrayList<>();
              while ( clazz != null && clazz != Object.class ) {
                     fields.addAll(Arrays.asList(clazz.getDeclaredFields()));
                     clazz = clazz.getSuperclass();
              }
              return fields;
       }


       /**
        Infers the referenced class from field name.
        Conventions:
        - "academyId" -> Academy.class
        - "student_id" -> Student.class
        - "courseId" -> Course.class
        */
       private Class<?> inferReferencedClass(String fieldName , Class<?> contextClass) {
              // Remove "id" or "_id" suffix
              String className = fieldName.replaceAll("(_?id)$" , "");

              // Capitalize first letter
              if ( !className.isEmpty() ) {
                     className = className.substring(0 , 1).toUpperCase()
                             + className.substring(1).toLowerCase();

                     // Try common package locations
                     String[] possiblePackages = {
                            contextClass.getPackage().getName(), // Same package
                     //            "academy_management.models",         // Default models package
                     //            "models",                            // Simple models package
                     //            ""                                   // Default package
                     };

                     for ( String pkg : possiblePackages ) {
                            String fullClassName = pkg.isEmpty() ? className : pkg + "." + className;
                            try {
                                   Class<?> clazz = Class.forName(fullClassName);
                                   if ( BaseEntity.class.isAssignableFrom(clazz) ) {
                                          return clazz;
                                   }
                            } catch ( ClassNotFoundException e ) {
                                   // Try next package
                            }
                     }
              }

              return null;
       }


       /**
        Gets all entities that reference this entity (reverse dependencies).
        Useful for determining creation order.

        @param entityClass
        @param allEntities

        @return
        */
       public List<Class<? extends BaseEntity>> getReferencingEntities(
               Class<? extends BaseEntity> entityClass ,
               Class<? extends BaseEntity>[] allEntities) {

              List<Class<? extends BaseEntity>> referencing = new ArrayList<>();

              for ( Class<? extends BaseEntity> otherEntity : allEntities ) {
                     if ( otherEntity.equals(entityClass) ) {
                            continue;
                     }

                     List<Field> fields = getAllFields(otherEntity);
                     fields
                             .stream()
                             .map((field) -> {
                                    DbForeignKey foreignKey = field.getAnnotation(DbForeignKey.class);
                                    if ( foreignKey != null && foreignKey.references().equals(entityClass) ) {
                                           if ( !referencing.contains(otherEntity) ) {
                                                  referencing.add(otherEntity);
                                           }
                                    }
                                    // Also check by naming convention
                                    String fieldName = field.getName().toLowerCase();
                                    return fieldName;
                             }).forEachOrdered((fieldName) -> {
                            String entitySimpleName = entityClass.getSimpleName().toLowerCase();
                            if ( (fieldName.equals(entitySimpleName + "id")
                                    || fieldName.equals(entitySimpleName + "_id"))
                                    && !referencing.contains(otherEntity) ) {
                                   referencing.add(otherEntity);
                            }
                     });
              }

              return referencing;
       }


       /**
        Drops all tables (for testing/development).
        * @param entityClasses
        */
       public void dropAllTables(Class<? extends BaseEntity>... entityClasses) {
              // Drop in reverse order of creation
              Collections.reverse(creationOrder);

              for ( String entityName : creationOrder ) {
                     for ( Class<? extends BaseEntity> entityClass : entityClasses ) {
                            if ( entityClass.getSimpleName().equals(entityName) ) {
                                   dropTableForEntity(entityClass);
                                   break;
                            }
                     }
              }

              tablesCreated.clear();
              creationOrder.clear();
       }


       /**
        Drops table for a single entity.

        @param <T>
        @param entityClass
        */
       public <T extends BaseEntity> void dropTableForEntity(Class<T> entityClass) {
              try {
                     GenericRepository<T> repository = new GenericRepository<>(connection , entityClass);
                     String dropSQL = "DROP TABLE IF EXISTS " + repository.getTableName();
                     repository.executeUpdate(dropSQL);
                     System.out.println("Dropped table: " + repository.getTableName());
                     tablesCreated.remove(entityClass);
              } catch ( ConnectionException e ) {
                     System.err.println("Failed to drop table for " + entityClass.getSimpleName() + ": " + e.getMessage());
              }
       }


       /**
        Resets the table creation state (useful for tests).
        */
       public void reset() {
              tablesCreated.clear();
              creationOrder.clear();
       }


       /**
        Checks if a table exists in the database.
        */
       public <T extends BaseEntity> boolean tableExists(Class<T> entityClass) {
              try {
                     GenericRepository<T> repository = new GenericRepository<>(connection , entityClass);
                     String checkSQL = "SELECT name FROM sqlite_master WHERE type='table' AND name=?";
                     return repository.querySingle(checkSQL , rs -> true , repository.getTableName()) != null;
              } catch ( Exception e ) {
                     return false;
              }
       }

}
