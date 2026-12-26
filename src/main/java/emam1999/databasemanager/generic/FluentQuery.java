package emam1999.databasemanager.generic;

import java.util.List;

public interface FluentQuery<T extends BaseEntity> {

       FluentQuery<T> where(String condition , Object... params);


       FluentQuery<T> orWhere(String condition , Object... params);


       FluentQuery<T> groupBy(String... column);


       FluentQuery<T> orderBy(String... column);


//       FluentQuery<T> reverseOrderBy(String... column);


       FluentQuery<T> limit(int limit);


       FluentQuery<T> offset(int offset);


       FluentQuery<T> distinct();


       FluentQuery<T> searchBy(Object searchTerm , String... columns);


       FluentQuery<T> searchByIgnoreCase(Object searchTerm , String... columns);


       FluentQuery<T> select(String... columns);


       List<T> execute();


       T first();


       long count();

}
