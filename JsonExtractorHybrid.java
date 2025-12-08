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
            return element != null ? element.toString() : null;
        }
    }
    
    /**
     * Извлекает вложенное значение с использованием кэшированного парсера пути.
     */
    private String extractNestedValue(JsonObject root, String path) {
        try {
            // Получаем или создаем парсер пути из кэша
            PathParser parser = pathCache.computeIfAbsent(path, PathParser::new);
            
            JsonElement current = root;
            
            for (PathOperation op : parser.getOperations()) {
                if (op.isArrayIndex()) {
                    if (current.isJsonArray()) {
                        JsonArray array = current.getAsJsonArray();
                        int index = op.getIndex();
                        if (index >= 0 && index < array.size()) {
                            current = array.get(index);
                        } else {
                            fail("Не найден путь: " + path + " (индекс " + index + " выходит за границы массива размером " + array.size() + ")");
                            return null;
                        }
                    } else {
                        fail("Не найден путь: " + path + " (ожидался массив, но найден: " + current.getClass().getSimpleName() + ")");
                        return null;
                    }
                } else {
                    if (current.isJsonObject()) {
                        JsonObject obj = current.getAsJsonObject();
                        current = obj.get(op.getKey());
                        if (current == null) {
                            fail("Не найден путь: " + path + " (ключ '" + op.getKey() + "' отсутствует в объекте)");
                            return null;
                        }
                    } else {
                        fail("Не найден путь: " + path + " (ожидался объект, но найден: " + current.getClass().getSimpleName() + ")");
                        return null;
                    }
                }
            }
            
            if (current == null) {
                fail("Не найден путь: " + path + " (результат null)");
            }
            return current != null ? current.toString() : null;
        } catch (Exception e) {
            fail("Не найден путь: " + path + " (ошибка при обработке: " + e.getMessage() + ")");
            return null;
        }
    }
    
    /**
     * Парсер пути, который компилируется один раз и переиспользуется.
     */
    private static class PathParser {
        private final java.util.List<PathOperation> operations;
        
        PathParser(String path) {
            this.operations = parsePath(path);
        }
        
        java.util.List<PathOperation> getOperations() {
            return operations;
        }
        
        private java.util.List<PathOperation> parsePath(String path) {
            java.util.List<PathOperation> ops = new java.util.ArrayList<>();
            int i = 0;
            
            while (i < path.length()) {
                // Пропускаем точку
                if (path.charAt(i) == '.') {
                    i++;
                    continue;
                }
                
                // Извлекаем ключ
                int keyStart = i;
                while (i < path.length() && path.charAt(i) != '.' && path.charAt(i) != '[') {
                    i++;
                }
                String key = path.substring(keyStart, i);
                
                if (!key.isEmpty()) {
                    ops.add(new PathOperation(key));
                }
                
                // Обработка индекса массива
                if (i < path.length() && path.charAt(i) == '[') {
                    i++; // пропускаем '['
                    int indexStart = i;
                    while (i < path.length() && path.charAt(i) != ']') {
                        i++;
                    }
                    if (i < path.length()) {
                        int index = Integer.parseInt(path.substring(indexStart, i));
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
