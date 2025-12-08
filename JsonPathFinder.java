import java.util.*;
import org.json.JSONObject;
import org.json.JSONArray;

public class JsonPathFinder {
    
    public static void main(String[] args) {
        String text = "deliveryIntervalDto : \"ResponseBody: \"{\\\"offers\\\":[{\\\"price\\\":{\\\"currency\\\":\\\"RUB\\\",\\\"surgeRatio\\\":1.0,\\\"totalPrice\\\":\\\"36\\\",\\\"totalPriceWithVat\\\":\\\"43.2\\\",\\\"basePrice\\\":\\\"36\\\"},\\\"pickupIntervalDto\\\":{\\\"from\\\":\\\"2025-12-08T16:32:27.145356 00:00\\\",\\\"to\\\":\\\"2025-12-08T17:03:05.145356 00:00\\\"},\\\"deliveryIntervalDto\\\":{\\\"from\\\":\\\"2025-12-08T16:32:27.145356 00:00\\\",\\\"to\\\":\\\"2025-12-08T17:18:51.145356 00:00\\\"},\\\"payload\\\":\\\"offer-payload-redis/v1/81f945d9311e421bab53c494f34a4482/3\\\",\\\"taxiClass\\\":\\\"express\\\",\\\"description\\\":\\\"express\\\",\\\"offerTtl\\\":\\\"2025-12-08T16:35:27.145356 00:00\\\"}]}\"";
        
        try {
            // Извлекаем JSON из текста
            String jsonString = extractJsonFromText(text);
            System.out.println("Извлеченный JSON:");
            System.out.println(jsonString);
            System.out.println("\n");
            
            // Парсим JSON
            JSONObject json = new JSONObject(jsonString);
            
            // Выводим красивый JSON
            System.out.println("Отформатированный JSON:");
            System.out.println(json.toString(2));
            System.out.println("\n");
            
            // Находим все пути к полю deliveryIntervalDto
            System.out.println("Поиск путей к полю 'deliveryIntervalDto':");
            List<String> paths = findFieldPaths(json, "deliveryIntervalDto", "");
            
            if (paths.isEmpty()) {
                System.out.println("Поле 'deliveryIntervalDto' не найдено");
            } else {
                for (String path : paths) {
                    System.out.println("Путь: " + path);
                    Object value = getValueByPath(json, path);
                    System.out.println("Значение: " + value.toString());
                    System.out.println();
                }
            }
            
            // Демонстрация получения значения по конкретному пути
            System.out.println("Пример получения значения по пути:");
            String examplePath = "offers[0].deliveryIntervalDto";
            Object deliveryInterval = getValueByPath(json, examplePath);
            if (deliveryInterval != null) {
                System.out.println("Путь: " + examplePath);
                System.out.println("Значение: " + deliveryInterval.toString());
                if (deliveryInterval instanceof JSONObject) {
                    JSONObject dto = (JSONObject) deliveryInterval;
                    System.out.println("  from: " + dto.optString("from"));
                    System.out.println("  to: " + dto.optString("to"));
                }
            }
            
        } catch (Exception e) {
            System.err.println("Ошибка при обработке JSON:");
            e.printStackTrace();
        }
    }
    
    /**
     * Извлекает JSON строку из текста
     * Ищет JSON после "ResponseBody: " или между кавычками
     */
    public static String extractJsonFromText(String text) {
        // Ищем JSON после "ResponseBody: "
        int responseBodyIndex = text.indexOf("ResponseBody: ");
        if (responseBodyIndex != -1) {
            String afterResponseBody = text.substring(responseBodyIndex + "ResponseBody: ".length());
            // Убираем начальные и конечные кавычки если есть
            afterResponseBody = afterResponseBody.trim();
            if (afterResponseBody.startsWith("\"") && afterResponseBody.endsWith("\"")) {
                afterResponseBody = afterResponseBody.substring(1, afterResponseBody.length() - 1);
            }
            // Раскодируем экранированные кавычки
            afterResponseBody = afterResponseBody.replace("\\\"", "\"");
            return afterResponseBody;
        }
        
        // Альтернативный вариант: ищем JSON объект в фигурных скобках
        int firstBrace = text.indexOf('{');
        int lastBrace = text.lastIndexOf('}');
        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            String jsonCandidate = text.substring(firstBrace, lastBrace + 1);
            // Раскодируем экранированные кавычки
            jsonCandidate = jsonCandidate.replace("\\\"", "\"");
            return jsonCandidate;
        }
        
        throw new IllegalArgumentException("Не удалось найти JSON в тексте");
    }
    
    /**
     * Находит все пути к указанному полю в JSON структуре
     */
    public static List<String> findFieldPaths(Object obj, String fieldName, String currentPath) {
        List<String> paths = new ArrayList<>();
        
        if (obj instanceof JSONObject) {
            JSONObject jsonObj = (JSONObject) obj;
            
            // Проверяем, есть ли это поле в текущем объекте
            if (jsonObj.has(fieldName)) {
                String fullPath = currentPath.isEmpty() ? fieldName : currentPath + "." + fieldName;
                paths.add(fullPath);
            }
            
            // Рекурсивно ищем в дочерних объектах
            for (String key : jsonObj.keySet()) {
                String newPath = currentPath.isEmpty() ? key : currentPath + "." + key;
                Object value = jsonObj.get(key);
                paths.addAll(findFieldPaths(value, fieldName, newPath));
            }
        } else if (obj instanceof JSONArray) {
            JSONArray jsonArray = (JSONArray) obj;
            for (int i = 0; i < jsonArray.length(); i++) {
                String newPath = currentPath + "[" + i + "]";
                Object value = jsonArray.get(i);
                paths.addAll(findFieldPaths(value, fieldName, newPath));
            }
        }
        
        return paths;
    }
    
    /**
     * Получает значение по пути к полю
     * Поддерживает пути вида: "offers[0].deliveryIntervalDto.from"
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
     * Выводит все пути к полям в JSON структуре (для отладки)
     */
    public static void printAllFieldPaths(Object obj, String prefix) {
        if (obj instanceof JSONObject) {
            JSONObject jsonObj = (JSONObject) obj;
            for (String key : jsonObj.keySet()) {
                String currentPath = prefix.isEmpty() ? key : prefix + "." + key;
                System.out.println(currentPath);
                
                Object value = jsonObj.get(key);
                if (value instanceof JSONObject || value instanceof JSONArray) {
                    printAllFieldPaths(value, currentPath);
                }
            }
        } else if (obj instanceof JSONArray) {
            JSONArray jsonArray = (JSONArray) obj;
            for (int i = 0; i < jsonArray.length(); i++) {
                String currentPath = prefix + "[" + i + "]";
                System.out.println(currentPath);
                
                Object value = jsonArray.get(i);
                if (value instanceof JSONObject || value instanceof JSONArray) {
                    printAllFieldPaths(value, currentPath);
                }
            }
        }
    }
}
