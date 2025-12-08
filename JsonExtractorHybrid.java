import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.commons.text.StringEscapeUtils;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Гибридная версия с кэшированием парсинга путей и JSON объектов.
 * Оптимизирована для высоконагруженных сценариев.
 */
public class JsonExtractorHybrid {
    
    // Кэш для парсинга JSON строки
    private String cachedJsonString;
    private JsonObject cachedJsonObject;
    
    // Кэш для предкомпилированных путей (Thread-safe)
    private final ConcurrentHashMap<String, PathParser> pathCache = new ConcurrentHashMap<>();
    
    /**
     * Извлекает значение из JSON по указанному пути.
     * Использует кэширование для оптимизации производительности.
     */
    public String extractJsonValueFromMessage(String message, String key) {
        String jsonStr = extractJsonString(message);
        
        // Кэширование парсинга JSON
        if (cachedJsonObject == null || !jsonStr.equals(cachedJsonString)) {
            cachedJsonObject = JsonParser.parseString(jsonStr).getAsJsonObject();
            cachedJsonString = jsonStr;
        }
        
        // Если ключ содержит точку или квадратные скобки, это вложенный путь
        if (key.contains(".") || key.contains("[")) {
            return extractNestedValue(cachedJsonObject, key);
        } else {
            // Простой случай - ключ верхнего уровня
            JsonElement element = cachedJsonObject.get(key);
            return element != null ? getJsonValueAsString(element) : null;
        }
    }
    
    /**
     * Извлекает вложенное значение с использованием кэшированного парсера пути.
     * Метод либо возвращает найденное значение, либо падает с ошибкой через fail().
     * 
     * @param root корневой JSON объект
     * @param key путь к значению
     * @return строковое представление найденного значения
     * @throws AssertionError если путь не найден или произошла ошибка обработки
     */
    private String extractNestedValue(JsonObject root, String key) {
        try {
            // Получаем или создаем парсер пути из кэша
            PathParser parser = pathCache.computeIfAbsent(key, PathParser::new);
            
            JsonElement current = root;
            
            for (PathOperation op : parser.getOperations()) {
                if (op.isArrayIndex()) {
                    if (current.isJsonArray()) {
                        JsonArray array = current.getAsJsonArray();
                        int index = op.getIndex();
                        if (index >= 0 && index < array.size()) {
                            current = array.get(index);
                        } else {
                            fail("Не найден путь: " + key + " - индекс " + index + " выходит за границы массива (размер массива: " + array.size() + ")");
                        }
                    } else {
                        fail("Не найден путь: " + key + " - ожидался массив для доступа по индексу [" + op.getIndex() + "], но найден тип: " + getJsonElementType(current));
                    }
                } else {
                    if (current.isJsonObject()) {
                        JsonObject obj = current.getAsJsonObject();
                        current = obj.get(op.getKey());
                        if (current == null) {
                            fail("Не найден путь: " + key + " - ключ '" + op.getKey() + "' отсутствует в объекте");
                        }
                    } else {
                        fail("Не найден путь: " + key + " - ожидался объект для доступа к ключу '" + op.getKey() + "', но найден тип: " + getJsonElementType(current));
                    }
                }
            }
            
            if (current == null) {
                fail("Не найден путь: " + key + " - результат null после обработки пути");
            }
            return getJsonValueAsString(current);
        } catch (NumberFormatException e) {
            fail("Не найден путь: " + key + " - ошибка парсинга индекса массива: " + e.getMessage());
            throw new AssertionError(); // Этот код недостижим, но нужен для компиляции
        } catch (Exception e) {
            fail("Не найден путь: " + key + " - ошибка при обработке пути: " + e.getMessage());
            throw new AssertionError(); // Этот код недостижим, но нужен для компиляции
        }
    }
    
    /**
     * Преобразует JSON элемент в строку, убирая кавычки для строковых значений.
     * 
     * @param element JSON элемент
     * @return строковое представление значения без кавычек для строк
     */
    private String getJsonValueAsString(JsonElement element) {
        if (element == null) {
            return null;
        }
        if (element.isJsonPrimitive()) {
            com.google.gson.JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isString()) {
                // Для строк возвращаем значение без кавычек
                return primitive.getAsString();
            } else {
                // Для чисел и булевых значений возвращаем как есть
                return primitive.toString();
            }
        }
        // Для объектов и массивов возвращаем JSON строку
        return element.toString();
    }
    
    /**
     * Возвращает тип JSON элемента для отладки.
     */
    private String getJsonElementType(JsonElement element) {
        if (element == null) {
            return "null";
        }
        if (element.isJsonObject()) {
            return "JsonObject";
        }
        if (element.isJsonArray()) {
            return "JsonArray";
        }
        if (element.isJsonPrimitive()) {
            return "JsonPrimitive (" + element.getAsJsonPrimitive().getAsString() + ")";
        }
        if (element.isJsonNull()) {
            return "JsonNull";
        }
        return element.getClass().getSimpleName();
    }
    
    /**
     * Парсер пути, который компилируется один раз и переиспользуется.
     */
    private static class PathParser {
        private final java.util.List<PathOperation> operations;
        
        PathParser(String key) {
            this.operations = parsePath(key);
        }
        
        java.util.List<PathOperation> getOperations() {
            return operations;
        }
        
        private java.util.List<PathOperation> parsePath(String key) {
            java.util.List<PathOperation> ops = new java.util.ArrayList<>();
            int i = 0;
            
            while (i < key.length()) {
                // Пропускаем точку
                if (key.charAt(i) == '.') {
                    i++;
                    continue;
                }
                
                // Извлекаем ключ
                int keyStart = i;
                while (i < key.length() && key.charAt(i) != '.' && key.charAt(i) != '[') {
                    i++;
                }
                String pathKey = key.substring(keyStart, i);
                
                if (!pathKey.isEmpty()) {
                    ops.add(new PathOperation(pathKey));
                }
                
                // Обработка индекса массива
                if (i < key.length() && key.charAt(i) == '[') {
                    i++; // пропускаем '['
                    int indexStart = i;
                    while (i < key.length() && key.charAt(i) != ']') {
                        i++;
                    }
                    if (i < key.length()) {
                        int index = Integer.parseInt(key.substring(indexStart, i));
                        ops.add(new PathOperation(index));
                        i++; // пропускаем ']'
                    }
                }
            }
            
            return ops;
        }
    }
    
    /**
     * Операция пути (ключ объекта или индекс массива).
     */
    private static class PathOperation {
        private final String key;
        private final int index;
        private final boolean isArrayIndex;
        
        PathOperation(String key) {
            this.key = key;
            this.index = -1;
            this.isArrayIndex = false;
        }
        
        PathOperation(int index) {
            this.key = null;
            this.index = index;
            this.isArrayIndex = true;
        }
        
        boolean isArrayIndex() {
            return isArrayIndex;
        }
        
        String getKey() {
            return key;
        }
        
        int getIndex() {
            return index;
        }
    }
    
    /**
     * Извлекает JSON строку из сообщения.
     */
    private String extractJsonString(String message) {
        return StringEscapeUtils.unescapeJava(
                message.replaceAll("^[^{]*", "")
                        .replaceAll("[^}]*$", "")
                        .replaceAll("^\"|\"$", ""));
    }
    
    /**
     * Очищает кэш (полезно при работе с разными сообщениями).
     */
    public void clearCache() {
        cachedJsonObject = null;
        cachedJsonString = null;
        pathCache.clear();
    }
    
    /**
     * Предзагружает пути в кэш для оптимизации.
     */
    public void preloadPaths(String... paths) {
        for (String path : paths) {
            pathCache.computeIfAbsent(path, PathParser::new);
        }
    }
}
