/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.databasemanager.exceptions;

/**

 @author MOHAMMED
 */
public class ConnectionException extends Exception {

       public ConnectionException() {
              super("");
       }


       public ConnectionException(String message) {
              super("Connection Error: "+message);
       }

}
