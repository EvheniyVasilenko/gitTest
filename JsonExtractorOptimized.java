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
            return element != null ? getJsonValueAsString(element) : null;
        }
    }
    
    /**
     * Оптимизированная версия с эффективным парсингом пути.
     * Путь разбивается на части один раз за вызов.
     * Метод либо возвращает найденное значение, либо падает с ошибкой через fail().
     * 
     * @param root корневой JSON объект
     * @param key путь к значению
     * @return строковое представление найденного значения
     * @throws AssertionError если путь не найден или произошла ошибка обработки
     */
    private String extractNestedValue(JsonObject root, String key) {
        try {
            // Парсим путь в список операций
            List<PathSegment> segments = parsePath(key);
            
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
                            fail("Не найден путь: " + key + " - индекс " + index + " выходит за границы массива (размер массива: " + array.size() + ")");
                        }
                    } else {
                        fail("Не найден путь: " + key + " - ожидался массив для доступа по индексу [" + segment.getIndex() + "], но найден тип: " + getJsonElementType(current));
                    }
                } else {
                    // Доступ к ключу объекта
                    if (current.isJsonObject()) {
                        JsonObject obj = current.getAsJsonObject();
                        current = obj.get(segment.getKey());
                        if (current == null) {
                            fail("Не найден путь: " + key + " - ключ '" + segment.getKey() + "' отсутствует в объекте");
                        }
                    } else {
                        fail("Не найден путь: " + key + " - ожидался объект для доступа к ключу '" + segment.getKey() + "', но найден тип: " + getJsonElementType(current));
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
     * Парсит путь на сегменты эффективным способом.
     * Использует простой итеративный подход без регулярных выражений.
     */
    private List<PathSegment> parsePath(String key) {
        List<PathSegment> segments = new ArrayList<>();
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
                segments.add(new PathSegment(pathKey));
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
