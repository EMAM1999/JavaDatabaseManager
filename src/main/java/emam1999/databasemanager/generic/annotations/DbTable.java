package emam1999.databasemanager.generic.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface DbTable {

       String name() default "";


       String[] indexes() default {};


       // Optional: specify creation order (useful for dependencies)
       int creationOrder() default 0;

}
