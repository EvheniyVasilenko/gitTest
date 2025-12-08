import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.commons.text.StringEscapeUtils;

import static org.junit.jupiter.api.Assertions.fail;

public class JsonExtractor {
    
    /**
     * Извлекает значение из JSON по указанному пути.
     * Поддерживает вложенные пути, например: "offers[0].price" или "offers[0].price.totalPrice"
     * 
     * @param message исходное сообщение с JSON
     * @param key путь к значению (например, "offers", "offers[0].price", "offers[0].price.totalPrice")
     * @return строковое представление найденного значения или null, если значение не найдено
     */
    public String extractJsonValueFromMessage(String message, String key) {
        String jsonStr = extractJsonString(message);
        JsonObject jsonObject = JsonParser.parseString(jsonStr).getAsJsonObject();
        
        // Если ключ содержит точку или квадратные скобки, это вложенный путь
        if (key.contains(".") || key.contains("[")) {
            return extractNestedValue(jsonObject, key);
        } else {
            // Простой случай - ключ верхнего уровня
            JsonElement element = jsonObject.get(key);
            return element != null ? getJsonValueAsString(element) : null;
        }
    }
    
    /**
     * Извлекает вложенное значение из JSON объекта по указанному пути.
     * Метод либо возвращает найденное значение, либо падает с ошибкой через fail().
     * 
     * @param root корневой JSON объект
     * @param key путь к значению (например, "offers[0].price.totalPrice")
     * @return строковое представление найденного значения
     * @throws AssertionError если путь не найден или произошла ошибка обработки
     */
    private String extractNestedValue(JsonObject root, String key) {
        try {
            JsonElement current = root;
            
            // Парсим путь по частям
            int i = 0;
            while (i < key.length()) {
                // Пропускаем точку, если она есть
                if (key.charAt(i) == '.') {
                    i++;
                    continue;
                }
                
                // Извлекаем имя ключа до точки или квадратной скобки
                int keyStart = i;
                while (i < key.length() && key.charAt(i) != '.' && key.charAt(i) != '[') {
                    i++;
                }
                String pathKey = key.substring(keyStart, i);
                
                // Если это не пустой ключ, получаем значение из объекта
                if (!pathKey.isEmpty()) {
                    if (current.isJsonObject()) {
                        JsonObject obj = current.getAsJsonObject();
                        current = obj.get(pathKey);
                        if (current == null) {
                            fail("Не найден путь: " + key + " - ключ '" + pathKey + "' отсутствует в объекте");
                        }
                    } else {
                        fail("Не найден путь: " + key + " - ожидался объект для доступа к ключу '" + pathKey + "', но найден тип: " + getJsonElementType(current));
                    }
                }
                
                // Обработка индекса массива: "[0]"
                if (i < key.length() && key.charAt(i) == '[') {
                    int bracketStart = i;
                    i++; // пропускаем '['
                    
                    // Находим закрывающую скобку
                    while (i < key.length() && key.charAt(i) != ']') {
                        i++;
                    }
                    
                    if (i < key.length() && key.charAt(i) == ']') {
                        String indexStr = key.substring(bracketStart + 1, i);
                        int index = Integer.parseInt(indexStr);
                        i++; // пропускаем ']'
                        
                        if (current.isJsonArray()) {
                            JsonArray array = current.getAsJsonArray();
                            if (index >= 0 && index < array.size()) {
                                current = array.get(index);
                            } else {
                                fail("Не найден путь: " + key + " - индекс " + index + " выходит за границы массива (размер массива: " + array.size() + ")");
                            }
                        } else {
                            fail("Не найден путь: " + key + " - ожидался массив для доступа по индексу [" + index + "], но найден тип: " + getJsonElementType(current));
                        }
                    } else {
                        fail("Не найден путь: " + key + " - незакрытая квадратная скобка в позиции " + bracketStart);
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
     * Извлекает JSON строку из сообщения.
     */
    private String extractJsonString(String message) {
        return StringEscapeUtils.unescapeJava(
                message.replaceAll("^[^{]*", "")
                        .replaceAll("[^}]*$", "")
                        .replaceAll("^\"|\"$", ""));
    }
}
