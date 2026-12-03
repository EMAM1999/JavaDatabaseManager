package databasemanager.generic;

import databasemanager.exceptions.ConnectionException;
import databasemanager.generic.enums.DataStatus;
import databasemanager.services.Helper;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public class GenericService<T extends BaseEntity> implements Helper.DateTimeParser {

       public final GenericRepository<T> repository;


       public GenericService(Connection connection , Class<T> entityClass) throws ConnectionException {
              this.repository = new GenericRepository<>(connection , entityClass);
       }


       // Add
       public boolean save(T entity) {
              return repository.save(entity);
       }


       ////////////////////////////
       ////////////////////////////
       public List<Object[]> executeSelect(String sql , Object... params) {
              return repository.executeSelect(sql , Arrays.asList(params));
       }


       public int executeUpdate(String sql , Object... params) {
              return repository.executeUpdate(sql , Arrays.asList(params));
       }


       // Fluent API methods
       private QueryBuilder<T> query() {
              return repository.queryBuilder();
       }


       public QueryBuilder<T> getAll() {
              return repository.queryBuilder().where("status != ?" , DataStatus.DELETED.name());
       }


       public QueryBuilder<T> getAllActive() {
              return repository.findAllActive();
       }


       public QueryBuilder<T> getAllInactive() {
              return repository.findAllInactive();
       }


       public QueryBuilder<T> getAllDeleted() {
              return repository.findAllDeleted();
       }


       public QueryBuilder<T> getByColumn(String column , Object value) {
              return repository.findByColumn(column , value);
       }


       // Convenience method for backward compatibility
       public List<T> getAllAsList() {
              return getAll().execute();
       }

       ////////////////////////////
       ////////////////////////////

       // Get by ID
       public T get(int id) {
              return repository.findById(id);
       }


       // public List<T> getAll() {
       // return repository.findAll();
       // }
       // public List<T> getByConditions(String... conditions) {
       // return repository.findByConditions(conditions);
       // }
       // Get all active/inactive/deleted
       // public List<T> getAllActive() {
       // return repository.getAllActive();
       // }
       // public List<T> getAllInactive() {
       // return repository.getAllInactive();
       // }
       // public List<T> getAllDeleted() {
       // return repository.getAllDeleted();
       // }
       // Update
       public boolean update(T entity) {
              return repository.save(entity);
       }


       public boolean activate(int id) {
              return repository.activate(id);
       }


       public boolean deactivate(int id) {
              return repository.deactivate(id);
       }


       // Delete
       public boolean delete(int id) {
              return repository.delete(id);
       }


       public boolean hardDelete(int id) {
              return repository.hardDelete(id);
       }


       // === TRANSACTION SUPPORT ===
       public void beginTransaction() throws SQLException {
              repository.beginTransaction();
       }


       public void commitTransaction() throws SQLException {
              repository.commitTransaction();
       }


       public void rollbackTransaction() throws SQLException {
              repository.rollbackTransaction();
       }


       public <T> T inTransaction(Work<T> work) throws Exception {
              beginTransaction();
              try {
                     T result = work.run();
                     commitTransaction();
                     return result;
              } catch ( SQLException e ) {
                     rollbackTransaction();
                     throw e;
              }
       }

}
