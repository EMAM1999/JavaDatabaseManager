/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.databasemanager.utils;

import emam1999.databasemanager.generic.BaseEntity;

import emam1999.databasemanager.generic.annotations.DbField;
import emam1999.databasemanager.generic.enums.DataStatus;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 Converts BaseEntity subclasses to/from CSV format without any external library.
 Columns are derived from @DbField-annotated fields (including BaseEntity fields).

 @author MOHAMMED
 */
public class CsvFile {

       private static final String LINE_SEPARATOR = "\r\n";

       // ==================== Entity -> CSV ====================

       /** Convert a single entity to a CSV row (without header). */
       public static String convertEntity(BaseEntity entity) throws IllegalAccessException {
              if ( entity == null ) {
                     return "";
              }
              List<Field> fields = getCsvFields(entity.getClass());
              StringBuilder sb = new StringBuilder();
              for ( int i = 0 ; i < fields.size() ; i++ ) {
                     if ( i > 0 ) {
                            sb.append(',');
                     }
                     sb.append(escapeCsv(formatValue(fields.get(i).get(entity))));
              }
              return sb.toString();
       }


       /** Convert a list of entities to a full CSV document (header + rows). */
       public static String convertEntities(List<? extends BaseEntity> entities)
               throws IllegalAccessException {
              if ( entities == null || entities.isEmpty() ) {
                     return "";
              }
              Class<?> clazz = entities.get(0).getClass();
              List<Field> fields = getCsvFields(clazz);

              StringBuilder sb = new StringBuilder();

              // header
              for ( int i = 0 ; i < fields.size() ; i++ ) {
                     if ( i > 0 ) {
                            sb.append(',');
                     }
                     sb.append(escapeCsv(fields.get(i).getName()));
              }
              sb.append(LINE_SEPARATOR);

              // rows
              for ( BaseEntity entity : entities ) {
                     sb.append(convertEntity(entity)).append(LINE_SEPARATOR);
              }
              return sb.toString();
       }

       // ==================== CSV -> Entity ====================

       /**
        Convert a CSV string (with header row) into a list of entities of the given class.
        */
       public static <T extends BaseEntity> List<T> csvToEntities(String csv , Class<T> clazz)
               throws IllegalAccessException , InstantiationException {
              List<T> result = new ArrayList<>();
              if ( csv == null || csv.trim().isEmpty() ) {
                     return result;
              }

              List<String[]> rows = parseCsv(csv);
              if ( rows.isEmpty() ) {
                     return result;
              }

              // header row
              String[] header = rows.get(0);
              Map<String , Integer> columnIndex = new HashMap<>();
              for ( int i = 0 ; i < header.length ; i++ ) {
                     columnIndex.put(header[i].trim() , i);
              }

              // map of fieldName -> Field
              List<Field> fields = getCsvFields(clazz);
              Map<String , Field> fieldByName = new HashMap<>();
              for ( Field f : fields ) {
                     fieldByName.put(f.getName() , f);
              }

              // data rows
              for ( int r = 1 ; r < rows.size() ; r++ ) {
                     String[] row = rows.get(r);
                     if ( row.length == 0 || (row.length == 1 && row[0].isEmpty()) ) {
                            continue; // skip blank lines
                     }

                     @SuppressWarnings("deprecation")
                     T entity = clazz.newInstance();

                     for ( Map.Entry<String , Integer> entry : columnIndex.entrySet() ) {
                            String colName = entry.getKey();
                            int idx = entry.getValue();
                            if ( idx >= row.length ) {
                                   continue;
                            }
                            Field field = fieldByName.get(colName);
                            if ( field == null ) {
                                   continue;
                            }
                            String raw = row[idx];
                            Object value = parseValue(raw , field.getType());
                            field.set(entity , value);
                     }

                     result.add(entity);
              }

              return result;
       }


       /**
        Convert a single CSV row (no header) into an entity of the given class,
        using the class's @DbField field order.
        */
       public static <T extends BaseEntity> T csvRowToEntity(String csvRow , Class<T> clazz)
               throws IllegalAccessException , InstantiationException {
              if ( csvRow == null || csvRow.trim().isEmpty() ) {
                     return null;
              }
              List<String[]> parsed = parseCsv(csvRow);
              if ( parsed.isEmpty() ) {
                     return null;
              }
              String[] row = parsed.get(0);
              List<Field> fields = getCsvFields(clazz);

              T entity = clazz.newInstance();
              for ( int i = 0 ; i < fields.size() && i < row.length ; i++ ) {
                     Field field = fields.get(i);
                     Object value = parseValue(row[i] , field.getType());
                     field.set(entity , value);
              }
              return entity;
       }

       // ==================== Helpers ====================

       private static List<Field> getCsvFields(Class<?> clazz) {
              List<Field> result = new ArrayList<>();
              Class<?> current = clazz;
              while ( current != null && current != Object.class ) {
                     for ( Field f : current.getDeclaredFields() ) {
                            if ( f.isAnnotationPresent(DbField.class) ) {
                                   f.setAccessible(true);
                                   result.add(f);
                            }
                     }
                     current = current.getSuperclass();
              }
              result.sort(Comparator
                      .comparing((Field f) -> !"id".equals(f.getName()))
                      .thenComparing(Field::getName));
              return result;
       }


       private static String formatValue(Object value) {
              if ( value == null ) {
                     return "";
              }
              if ( value instanceof LocalDateTime
                      || value instanceof LocalDate
                      || value instanceof LocalTime ) {
                     return value.toString();
              }
              return value.toString();
       }


       private static String escapeCsv(String value) {
              if ( value == null ) {
                     return "";
              }
              boolean needsQuoting = value.indexOf(',') >= 0
                      || value.indexOf('"') >= 0
                      || value.indexOf('\n') >= 0
                      || value.indexOf('\r') >= 0;
              if ( !needsQuoting ) {
                     return value;
              }
              return "\"" + value.replace("\"" , "\"\"") + "\"";
       }


       /**
        Parse RFC 4180 CSV text into rows of fields.
        Handles quoted fields, embedded commas, embedded quotes, and CRLF/LF.
        */
       private static List<String[]> parseCsv(String csv) {
              List<String[]> rows = new ArrayList<>();
              List<String> currentRow = new ArrayList<>();
              StringBuilder field = new StringBuilder();
              boolean inQuotes = false;

              int i = 0;
              int len = csv.length();
              while ( i < len ) {
                     char c = csv.charAt(i);

                     if ( inQuotes ) {
                            if ( c == '"' ) {
                                   if ( i + 1 < len && csv.charAt(i + 1) == '"' ) {
                                          field.append('"');
                                          i += 2;
                                          continue;
                                   } else {
                                          inQuotes = false;
                                          i++;
                                          continue;
                                   }
                            } else {
                                   field.append(c);
                                   i++;
                                   continue;
                            }
                     } else {
                            if ( c == '"' ) {
                                   inQuotes = true;
                                   i++;
                                   continue;
                            } else if ( c == ',' ) {
                                   currentRow.add(field.toString());
                                   field.setLength(0);
                                   i++;
                                   continue;
                            } else if ( c == '\r' || c == '\n' ) {
                                   // end of row
                                   currentRow.add(field.toString());
                                   field.setLength(0);
                                   rows.add(currentRow.toArray(new String[0]));
                                   currentRow.clear();

                                   // handle CRLF
                                   if ( c == '\r' && i + 1 < len && csv.charAt(i + 1) == '\n' ) {
                                          i += 2;
                                   } else {
                                          i++;
                                   }
                                   continue;
                            } else {
                                   field.append(c);
                                   i++;
                                   continue;
                            }
                     }
              }

              // last field / row
              if ( field.length() > 0 || !currentRow.isEmpty() ) {
                     currentRow.add(field.toString());
                     rows.add(currentRow.toArray(new String[0]));
              }

              return rows;
       }


       private static Object parseValue(String raw , Class<?> type) {
              if ( raw == null ) {
                     return null;
              }
              String s = raw.trim();
              if ( s.isEmpty() ) {
                     if ( type == boolean.class || type == Boolean.class ) {
                            return false;
                     }
                     if ( type == int.class ) {
                            return 0;
                     }
                     if ( type == long.class ) {
                            return 0L;
                     }
                     if ( type == double.class ) {
                            return 0.0;
                     }
                     if ( type == float.class ) {
                            return 0f;
                     }
                     return null;
              }

              try {
                     if ( type == Integer.class || type == int.class ) {
                            return Integer.parseInt(s);
                     }
                     if ( type == Long.class || type == long.class ) {
                            return Long.parseLong(s);
                     }
                     if ( type == Double.class || type == double.class ) {
                            return Double.parseDouble(s);
                     }
                     if ( type == Float.class || type == float.class ) {
                            return Float.parseFloat(s);
                     }
                     if ( type == Boolean.class || type == boolean.class ) {
                            return s.equalsIgnoreCase("true") || s.equals("1");
                     }
                     if ( type == LocalDateTime.class ) {
                            return LocalDateTime.parse(s);
                     }
                     if ( type == LocalDate.class ) {
                            return LocalDate.parse(s);
                     }
                     if ( type == LocalTime.class ) {
                            return LocalTime.parse(s);
                     }
                     if ( type == DataStatus.class ) {
                            return DataStatus.valueOf(s.toUpperCase());
                     }
                     return raw;
              } catch ( Exception e ) {
                     // fall through and return null
              }
              return null;
       }

}
