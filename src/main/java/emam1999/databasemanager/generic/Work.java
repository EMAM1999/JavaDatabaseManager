/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.databasemanager.generic;

/**

 @author MOHAMMED
 */
@FunctionalInterface
public interface Work<T extends Object> {

       public T run()throws Exception;

}
