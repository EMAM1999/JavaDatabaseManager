/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.databasemanager.exceptions;

/**
 * 
 * @author MOHAMMED
 */
public class QueryException extends Exception {

       private final String query;

       public QueryException() {
              this("");
       }

       public QueryException(String query) {
              this("Error in sql while excuting the query", query);
       }

       public QueryException(String message, String query) {
              super(message);
              this.query = query;
       }

       public String getQuery() {
              return query;
       }
}
