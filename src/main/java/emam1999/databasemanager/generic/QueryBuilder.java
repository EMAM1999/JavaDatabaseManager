package emam1999.databasemanager.generic;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class QueryBuilder<T extends BaseEntity> implements FluentQuery<T> {

       private final GenericRepository<T> repository;
       private final StringBuilder conditions = new StringBuilder();
       private final List<Object> parameters = new ArrayList<>();
       private String[] groupBy;
       private String[] orderBy;
       private Integer limit;
       private Integer offset;
       private boolean distinct = false;
       private String[] selectColumns;


       public QueryBuilder(GenericRepository<T> repository) {
              this.repository = repository;
       }


       @Override
       public QueryBuilder<T> where(String condition , Object... params) {
              if ( conditions.length() > 0 ) {
                     conditions.append(" AND ");
              } else {
                     conditions.append(" WHERE ");
              }
              conditions.append(condition);

              if ( params != null ) {
                     parameters.addAll(Arrays.asList(params));
              }
              return this;
       }


       @Override
       public QueryBuilder<T> orWhere(String condition , Object... params) {
              if ( conditions.length() > 0 ) {
                     conditions.append(" OR ");
              } else {
                     conditions.append(" WHERE ");
              }
              conditions.append(condition);

              if ( params != null ) {
                     parameters.addAll(Arrays.asList(params));
              }
              return this;
       }


       @Override
       public QueryBuilder<T> searchBy(Object searchTerm , String... columns) {
              if ( searchTerm == null || columns == null || columns.length == 0 ) {
                     return this;
              }

              String searchValue = "%" + searchTerm.toString() + "%";

              StringBuilder searchCondition = new StringBuilder("(");
              for ( int i = 0 ; i < columns.length ; i++ ) {
                     if ( i > 0 ) {
                            searchCondition.append(" OR ");
                     }
                     searchCondition.append(columns[i]).append(" LIKE ?");
              }
              searchCondition.append(")");

              // Add the parameters for each column
              Object[] params = new Object[columns.length];
              for ( int i = 0 ; i < columns.length ; i++ ) {
                     params[i] = searchValue;
              }

              return where(searchCondition.toString() , params);
       }


       @Override
       // Case-insensitive version
       public QueryBuilder<T> searchByIgnoreCase(Object searchTerm , String... columns) {
              if ( searchTerm == null || columns == null || columns.length == 0 ) {
                     return this;
              }

              String searchValue = "%" + searchTerm.toString().toLowerCase() + "%";

              StringBuilder searchCondition = new StringBuilder("(");
              for ( int i = 0 ; i < columns.length ; i++ ) {
                     if ( i > 0 ) {
                            searchCondition.append(" OR ");
                     }
                     searchCondition.append("LOWER(").append(columns[i]).append(") LIKE ?");
              }
              searchCondition.append(")");

              // Add the parameters for each column
              Object[] params = new Object[columns.length];
              for ( int i = 0 ; i < columns.length ; i++ ) {
                     params[i] = searchValue;
              }

              return where(searchCondition.toString() , params);
       }


       @Override
       public QueryBuilder<T> groupBy(String... column) {
              this.groupBy = column;
              return this;
       }


       @Override
       public QueryBuilder<T> orderBy(String... column) {
              this.orderBy = column;
              return this;
       }


//       public QueryBuilder<T> reverseOrderBy(String column) {
//              this.orderBy = column + " DESC ";
//              return this;
//       }


       public QueryBuilder<T> orderById() {
              return this.orderBy("id");
       }


       @Override
       public QueryBuilder<T> limit(int limit) {
              this.limit = limit;
              return this;
       }


       @Override
       public QueryBuilder<T> offset(int offset) {
              this.offset = offset;
              return this;
       }


       @Override
       public QueryBuilder<T> distinct() {
              this.distinct = true;
              return this;
       }


       @Override
       public QueryBuilder<T> select(String... columns) {
              this.selectColumns = columns;
              return this;
       }


       public List<Object[]> run() {
              StringBuilder sql = new StringBuilder("SELECT ");

              if ( distinct ) {
                     sql.append("DISTINCT ");
              }

              if ( selectColumns != null && selectColumns.length > 0 ) {
                     sql.append(String.join(", " , selectColumns));
              } else {
                     sql.append("*");
              }

              sql.append(" FROM ").append(repository.getTableName());

              if ( conditions.length() > 0 ) {
                     sql.append(conditions);
              }

              if ( groupBy != null && groupBy.length > 0 ) {
                     sql.append(" GROUP BY ")
                             .append(String.join(", " , groupBy));
              }

              if ( orderBy != null && orderBy.length > 0 ) {
                     sql.append(" ORDER BY ")
                             .append(String.join(", " , orderBy));
              }

              if ( limit != null ) {
                     sql.append(" LIMIT ").append(limit);
              }

              if ( offset != null ) {
                     sql.append(" OFFSET ").append(offset);
              }

              return repository.executeSelect(sql.toString() , parameters.toArray());
       }


       @Override
       public List<T> execute() {
              StringBuilder sql = new StringBuilder("SELECT ");

              if ( distinct ) {
                     sql.append("DISTINCT ");
              }

//              if ( selectColumns != null && selectColumns.length > 0 ) {
//                     sql.append(String.join(", " , selectColumns));
//              } else {
              sql.append("*");
//              }

              sql.append(" FROM ").append(repository.getTableName());

              if ( conditions.length() > 0 ) {
                     sql.append(conditions);
              }

//              if ( groupBy != null ) {
//                     sql.append(" GROUP BY ").append(groupBy);
//              }
              if ( orderBy != null && orderBy.length > 0 ) {
                     sql.append(" ORDER BY ")
                             .append(String.join(", " , orderBy));
              }

              if ( limit != null ) {
                     sql.append(" LIMIT ").append(limit);
              }

              if ( offset != null ) {
                     sql.append(" OFFSET ").append(offset);
              }

              return repository.query(sql.toString() , parameters.toArray());
       }


       @Override
       public T first() {
              List<T> results = limit(1).execute();
              return results.isEmpty() ? null : results.get(0);
       }


       @Override
       public long count() {
              StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ")
                      .append(repository.getTableName());

              if ( conditions.length() > 0 ) {
                     sql.append(conditions);
              }

              long count = repository.querySingle(sql.toString() ,
                      rs -> {
                             try {
                                    return rs.getLong(1);
                             } catch ( SQLException ex ) {
                                    return 0l;
                             }
                      } ,
                      parameters.toArray());
              return count;
       }

}
