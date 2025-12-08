import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.commons.text.StringEscapeUtils;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Оптимизированная версия JsonExtractor с предкомпилированными путями и кэшированием.
 */
public class JsonExtractorOptimized {
    
    // Кэш для парсинга JSON строки
    private String cachedJsonString;
    private JsonObject cachedJsonObject;
    
    /**
     * Извлекает значение из JSON по указанному пути.
     * Оптимизированная версия с предкомпилированными путями.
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
     * Оптимизированная версия с эффективным парсингом пути.
     * Путь разбивается на части один раз за вызов.
     */
    private String extractNestedValue(JsonObject root, String path) {
        try {
            // Парсим путь в список операций
            List<PathSegment> segments = parsePath(path);
            
            JsonElement current = root;
            
            for (PathSegment segment : segments) {
                if (segment.isArrayIndex()) {
                    // Доступ к элементу массива
                    if (current.isJsonArray()) {
                        JsonArray array = current.getAsJsonArray();
                        int index = segment.getIndex();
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
                    // Доступ к ключу объекта
                    if (current.isJsonObject()) {
                        JsonObject obj = current.getAsJsonObject();
                        current = obj.get(segment.getKey());
                        if (current == null) {
                            fail("Не найден путь: " + path + " (ключ '" + segment.getKey() + "' отсутствует в объекте)");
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
     * Парсит путь на сегменты эффективным способом.
     * Использует простой итеративный подход без регулярных выражений.
     */
    private List<PathSegment> parsePath(String path) {
        List<PathSegment> segments = new ArrayList<>();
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
                segments.add(new PathSegment(key));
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
                    segments.add(new PathSegment(index));
                    i++; // пропускаем ']'
                }
            }
        }
        
        return segments;
    }
    
    /**
     * Внутренний класс для представления сегмента пути.
     */
    private static class PathSegment {
        private final String key;
        private final int index;
        private final boolean isArrayIndex;
        
        PathSegment(String key) {
            this.key = key;
            this.index = -1;
            this.isArrayIndex = false;
        }
        
        PathSegment(int index) {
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
    }
}
