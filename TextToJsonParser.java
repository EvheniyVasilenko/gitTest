import java.io.*;
import java.util.*;
import org.json.JSONObject;
import org.json.JSONArray;

public class TextToJsonParser {
    
    public static void main(String[] args) {
        try {
            // Читаем файл
            String text = readFile("Potter.txt");
            
            // Парсим текст в JSON
            JSONObject json = parseTextToJson(text);
            
            // Выводим JSON
            System.out.println("JSON структура:");
            System.out.println(json.toString(2));
            System.out.println("\n");
            
            // Демонстрация получения путей к полям
            System.out.println("Примеры путей к полям:");
            printFieldPaths(json, "");
            
            // Поиск значения по пути
            System.out.println("\nПоиск по путям:");
            String[] paths = {
                "title",
                "books[0].name",
                "books[1].year",
                "books[2].number"
            };
            
            for (String path : paths) {
                Object value = getValueByPath(json, path);
                System.out.println("Путь: " + path + " -> Значение: " + value);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Читает файл и возвращает его содержимое
     */
    public static String readFile(String filename) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }
    
    /**
     * Парсит текст в JSON структуру
     */
    public static JSONObject parseTextToJson(String text) {
        String[] lines = text.split("\n");
        JSONObject root = new JSONObject();
        JSONArray books = new JSONArray();
        
        // Первая строка - заголовок
        if (lines.length > 0) {
            root.put("title", lines[0].trim());
        }
        
        // Остальные строки - книги
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            
            JSONObject book = parseBookLine(line);
            if (book != null) {
                books.put(book);
            }
        }
        
        root.put("books", books);
        return root;
    }
    
    /**
     * Парсит строку с информацией о книге
     * Формат: "One The Philosopher's Stone (1997)"
     */
    private static JSONObject parseBookLine(String line) {
        JSONObject book = new JSONObject();
        
        // Извлекаем номер (One, Two, Three и т.д.)
        String[] parts = line.split(" ", 2);
        if (parts.length < 2) return null;
        
        String numberWord = parts[0];
        String rest = parts[1];
        
        // Преобразуем номер слова в число
        int number = wordToNumber(numberWord);
        book.put("number", number);
        book.put("numberWord", numberWord);
        
        // Извлекаем название и год из скобок
        int lastBracket = rest.lastIndexOf('(');
        if (lastBracket != -1 && rest.endsWith(")")) {
            String name = rest.substring(0, lastBracket).trim();
            String yearStr = rest.substring(lastBracket + 1, rest.length() - 1).trim();
            
            book.put("name", name);
            try {
                book.put("year", Integer.parseInt(yearStr));
            } catch (NumberFormatException e) {
                book.put("year", yearStr);
            }
        } else {
            book.put("name", rest);
        }
        
        return book;
    }
    
    /**
     * Преобразует слово-число в число
     */
    private static int wordToNumber(String word) {
        switch (word.toLowerCase()) {
            case "one": return 1;
            case "two": return 2;
            case "three": return 3;
            case "four": return 4;
            case "five": return 5;
            case "six": return 6;
            case "seven": return 7;
            case "eight": return 8;
            case "nine": return 9;
            case "ten": return 10;
            default: return 0;
        }
    }
    
    /**
     * Получает значение по пути к полю
     * Поддерживает пути вида: "title", "books[0].name", "books[1].year"
     */
    public static Object getValueByPath(JSONObject json, String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        
        String[] parts = path.split("\\.");
        Object current = json;
        
        for (String part : parts) {
            if (current == null) return null;
            
            // Проверяем, есть ли индекс массива
            if (part.contains("[")) {
                int bracketIndex = part.indexOf('[');
                String key = part.substring(0, bracketIndex);
                String indexStr = part.substring(bracketIndex + 1, part.indexOf(']'));
                
                if (current instanceof JSONObject) {
                    JSONObject obj = (JSONObject) current;
                    if (!obj.has(key)) return null;
                    Object arrayObj = obj.get(key);
                    
                    if (arrayObj instanceof JSONArray) {
                        JSONArray array = (JSONArray) arrayObj;
                        int index = Integer.parseInt(indexStr);
                        if (index >= 0 && index < array.length()) {
                            current = array.get(index);
                        } else {
                            return null;
                        }
                    } else {
                        return null;
                    }
                } else {
                    return null;
                }
            } else {
                // Обычное поле объекта
                if (current instanceof JSONObject) {
                    JSONObject obj = (JSONObject) current;
                    if (!obj.has(part)) return null;
                    current = obj.get(part);
                } else {
                    return null;
                }
            }
        }
        
        return current;
    }
    
    /**
     * Выводит все пути к полям в JSON структуре
     */
    public static void printFieldPaths(Object obj, String prefix) {
        if (obj instanceof JSONObject) {
            JSONObject jsonObj = (JSONObject) obj;
            for (String key : jsonObj.keySet()) {
                String currentPath = prefix.isEmpty() ? key : prefix + "." + key;
                System.out.println(currentPath);
                
                Object value = jsonObj.get(key);
                if (value instanceof JSONObject || value instanceof JSONArray) {
                    printFieldPaths(value, currentPath);
                }
            }
        } else if (obj instanceof JSONArray) {
            JSONArray jsonArray = (JSONArray) obj;
            for (int i = 0; i < jsonArray.length(); i++) {
                String currentPath = prefix + "[" + i + "]";
                System.out.println(currentPath);
                
                Object value = jsonArray.get(i);
                if (value instanceof JSONObject || value instanceof JSONArray) {
                    printFieldPaths(value, currentPath);
                }
            }
        }
    }
}
