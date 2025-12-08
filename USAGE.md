# Быстрый старт

## Извлечение JSON и поиск пути к полю `deliveryIntervalDto`

### Компиляция и запуск:

```bash
# Компиляция (скачает зависимости автоматически)
./compile.sh

# Запуск программы
java -cp ".:lib/json-20231013.jar" JsonPathFinder
```

### Результат:

Программа найдет путь к полю `deliveryIntervalDto`:
- **Путь:** `offers[0].deliveryIntervalDto`
- **Значение:** 
  ```json
  {
    "from": "2025-12-08T16:32:27.145356 00:00",
    "to": "2025-12-08T17:18:51.145356 00:00"
  }
  ```

### Использование в своем коде:

```java
// Извлечение JSON из текста
String jsonString = JsonPathFinder.extractJsonFromText(yourText);
JSONObject json = new JSONObject(jsonString);

// Поиск всех путей к полю
List<String> paths = JsonPathFinder.findFieldPaths(json, "deliveryIntervalDto", "");

// Получение значения по пути
Object value = JsonPathFinder.getValueByPath(json, "offers[0].deliveryIntervalDto");
```

### Примеры путей:

- `offers[0].deliveryIntervalDto` - объект с интервалом доставки
- `offers[0].deliveryIntervalDto.from` - время начала доставки
- `offers[0].deliveryIntervalDto.to` - время окончания доставки
- `offers[0].pickupIntervalDto` - интервал самовывоза
- `offers[0].price.totalPrice` - общая цена
