/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package databasemanager.services;

import java.time.LocalDate;
import java.time.LocalTime;

/**

 @author MOHAMMED
 */
public class Helper {

       public static class Time {

              public static boolean isOverlab(LocalTime start1 , LocalTime end1 ,
                      LocalTime start2 , LocalTime end2) {

                     return (end1.isAfter(start2) && start1.isBefore(start1))
                             || (!start1.isBefore(start2) && start1.isBefore(end2))
                             || (end1.isAfter(start2) && !end1.isAfter(end2));
              }

       }

       public static class Random {

              public static Object pick(Object... objects) {
                     return objects[generateNumber(0 , objects.length)];
              }


              public static LocalDate generateDate(LocalDate from , LocalDate to) {
                     int randomDays = generateNumber(0 , from.compareTo(to));
                     return from.plusDays(randomDays);
              }


              public static int generateNumber(int min , int max) {
                     return (int) (Math.random() * (max - min + 1) + min);
              }


              public static double generateNumber() {
                     return Math.random();
              }


              public static String generateString(int length) {
                     String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
                             + "abcdefghijklmnopqrstuvwxyz"
                             + "0123456789"
                             + "!@#$%&*";

                     StringBuilder sb = new StringBuilder(length);
                     for ( int i = 0 ; i < length ; i++ ) {
                            int idx = (int) (Math.random() * chars.length());
                            sb.append(chars.charAt(idx));
                     }
                     return sb.toString();
              }

       }

}
