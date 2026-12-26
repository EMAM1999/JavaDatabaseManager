/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.databasemanager.generic.enums;

/**

 @author MOHAMMED
 */
public enum AuditFieldType {
       NULL(""), CREATED_AT("created_at"), UPDATED_AT("updated_at"), STATUS("status");

       String name;


       private AuditFieldType(String name) {
              this.name = name;
       }


       @Override
       public String toString() {
              return name;
       }

}
