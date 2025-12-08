import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.commons.text.StringEscapeUtils;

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
            return element != null ? element.toString() : null;
        }
    }
    
    /**
     * Извлекает вложенное значение из JSON объекта по указанному пути.
     * 
     * @param root корневой JSON объект
     * @param path путь к значению (например, "offers[0].price.totalPrice")
     * @return строковое представление найденного значения или null
     */
    private String extractNestedValue(JsonObject root, String path) {
        try {
            JsonElement current = root;
            
            // Парсим путь по частям
            int i = 0;
            while (i < path.length()) {
                // Пропускаем точку, если она есть
                if (path.charAt(i) == '.') {
                    i++;
                    continue;
                }
                
                // Извлекаем имя ключа до точки или квадратной скобки
                int keyStart = i;
                while (i < path.length() && path.charAt(i) != '.' && path.charAt(i) != '[') {
                    i++;
                }
                String key = path.substring(keyStart, i);
                
                // Если это не пустой ключ, получаем значение из объекта
                if (!key.isEmpty()) {
                    if (current.isJsonObject()) {
                        JsonObject obj = current.getAsJsonObject();
                        current = obj.get(key);
                        if (current == null) {
                            return null;
                        }
                    } else {
                        return null;
                    }
                }
                
                // Обработка индекса массива: "[0]"
                if (i < path.length() && path.charAt(i) == '[') {
                    int bracketStart = i;
                    i++; // пропускаем '['
                    
                    // Находим закрывающую скобку
                    while (i < path.length() && path.charAt(i) != ']') {
                        i++;
                    }
                    
                    if (i < path.length() && path.charAt(i) == ']') {
                        String indexStr = path.substring(bracketStart + 1, i);
                        int index = Integer.parseInt(indexStr);
                        i++; // пропускаем ']'
                        
                        if (current.isJsonArray()) {
                            JsonArray array = current.getAsJsonArray();
                            if (index >= 0 && index < array.size()) {
                                current = array.get(index);
                            } else {
                                return null;
                            }
                        } else {
                            return null;
                        }
                    } else {
                        return null; // незакрытая скобка
                    }
                }
            }
            
            return current != null ? current.toString() : null;
        } catch (Exception e) {
            return null;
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
}
