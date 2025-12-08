import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.apache.commons.text.StringEscapeUtils;

/**
 * Версия с использованием библиотеки JsonPath (Jayway JsonPath).
 * Это самая популярная и производительная библиотека для работы с JSON path в Java.
 * 
 * Зависимости (Maven):
 * <dependency>
 *     <groupId>com.jayway.jsonpath</groupId>
 *     <artifactId>json-path</artifactId>
 *     <version>2.9.0</version>
 * </dependency>
 * 
 * Или Gradle:
 * implementation 'com.jayway.jsonpath:json-path:2.9.0'
 */
public class JsonExtractorWithJsonPath {
    
    /**
     * Извлекает значение из JSON по указанному пути.
     * Поддерживает стандартный синтаксис JsonPath:
     * - "offers[0].price" 
     * - "$.offers[0].price.totalPrice"
     * - "$.offers[*].price" (все цены)
     * 
     * @param message исходное сообщение с JSON
     * @param key путь к значению (может быть с префиксом $ или без)
     * @return строковое представление найденного значения или null, если значение не найдено
     */
    public String extractJsonValueFromMessage(String message, String key) {
        String jsonStr = extractJsonString(message);
        
        try {
            // Нормализуем путь: добавляем $ в начало, если его нет
            String normalizedPath = normalizePath(key);
            
            // JsonPath может вернуть Object, List или null
            Object result = JsonPath.read(jsonStr, normalizedPath);
            
            if (result == null) {
                return null;
            }
            
            // Если результат - список с одним элементом, возвращаем его
            if (result instanceof java.util.List) {
                java.util.List<?> list = (java.util.List<?>) result;
                if (list.isEmpty()) {
                    return null;
                }
                // Если один элемент, возвращаем его, иначе весь список
                return list.size() == 1 ? String.valueOf(list.get(0)) : result.toString();
            }
            
            return result.toString();
        } catch (PathNotFoundException e) {
            return null;
        } catch (Exception e) {
            // Логируем ошибку при необходимости
            return null;
        }
    }
    
    /**
     * Нормализует путь JsonPath: добавляет $ в начало, если его нет.
     * Конвертирует синтаксис "offers[0].price" в "$.offers[0].price"
     */
    private String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return "$";
        }
        
        // Если путь уже начинается с $, возвращаем как есть
        if (path.startsWith("$")) {
            return path;
        }
        
        // Добавляем $ в начало
        return "$." + path;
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
     * Извлекает значение с предкомпилированным JsonPath (для частых запросов).
     * Это более эффективно, если вы часто используете один и тот же путь.
     */
    public String extractJsonValueWithCompiledPath(String message, com.jayway.jsonpath.JsonPath compiledPath) {
        String jsonStr = extractJsonString(message);
        
        try {
            Object result = compiledPath.read(jsonStr);
            
            if (result == null) {
                return null;
            }
            
            if (result instanceof java.util.List) {
                java.util.List<?> list = (java.util.List<?>) result;
                if (list.isEmpty()) {
                    return null;
                }
                return list.size() == 1 ? String.valueOf(list.get(0)) : result.toString();
            }
            
            return result.toString();
        } catch (PathNotFoundException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Создает предкомпилированный JsonPath для переиспользования.
     * Используйте этот метод, если один и тот же путь используется многократно.
     */
    public com.jayway.jsonpath.JsonPath compilePath(String path) {
        String normalizedPath = normalizePath(path);
        return JsonPath.compile(normalizedPath);
    }
}
