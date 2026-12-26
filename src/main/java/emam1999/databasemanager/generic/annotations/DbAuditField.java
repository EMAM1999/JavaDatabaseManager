package emam1999.databasemanager.generic.annotations;

import emam1999.databasemanager.generic.enums.AuditFieldType;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface DbAuditField {

       AuditFieldType type() default AuditFieldType.NULL;

}
