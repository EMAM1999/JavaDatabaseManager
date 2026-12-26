package emam1999.databasemanager.generic.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface DbForeignKey {

       Class<?> references();


       String column() default "";


       String onDelete() default "RESTRICT";


       String onUpdate() default "CASCADE";

}
