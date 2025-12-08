# Парсер текста в JSON на Java

Набор программ для преобразования текста в JSON структуру и поиска путей к полям.

## Структура проекта

- `TextToJsonParser.java` - парсер текстового файла в JSON
- `JsonPathFinder.java` - извлечение JSON из текста и поиск путей к полям (например, `deliveryIntervalDto`)
- `Potter.txt` - пример текстового файла
- `pom.xml` - конфигурация Maven с зависимостями

## Зависимости

Проект использует библиотеку `org.json` для работы с JSON.

## Компиляция и запуск

### С Maven:
```bash
mvn compile
mvn exec:java -Dexec.mainClass="TextToJsonParser"
mvn exec:java -Dexec.mainClass="JsonPathFinder"
```

### Без Maven (если библиотека json.jar в classpath):
```bash
javac -cp ".:json-20231013.jar" *.java
java -cp ".:json-20231013.jar" TextToJsonParser
java -cp ".:json-20231013.jar" JsonPathFinder
```

## Использование

### TextToJsonParser
Программа автоматически:
1. Читает файл `Potter.txt`
2. Парсит его в JSON структуру
3. Выводит полную JSON структуру
4. Показывает все возможные пути к полям
5. Демонстрирует поиск значений по путям

### JsonPathFinder
Программа для работы с JSON, встроенным в текст:
1. Извлекает JSON из текста (ищет после "ResponseBody: " или в фигурных скобках)
2. Парсит JSON структуру
3. Находит все пути к указанному полю (например, `deliveryIntervalDto`)
4. Выводит значения найденных полей

## Примеры путей к полям

### Для TextToJsonParser:
- `title` - заголовок
- `books[0].name` - название первой книги
- `books[0].year` - год первой книги
- `books[0].number` - номер первой книги

### Для JsonPathFinder:
- `offers[0].deliveryIntervalDto` - интервал доставки первого оффера
- `offers[0].deliveryIntervalDto.from` - время начала доставки
- `offers[0].deliveryIntervalDto.to` - время окончания доставки
- `offers[0].pickupIntervalDto` - интервал самовывоза

## Методы API

### TextToJsonParser

#### `parseTextToJson(String text)`
Преобразует текст в JSONObject.

#### `getValueByPath(JSONObject json, String path)`
Получает значение по пути к полю. Поддерживает:
- Простые пути: `"title"`
- Пути с массивами: `"books[0].name"`
- Вложенные пути: `"books[1].year"`

#### `printFieldPaths(Object obj, String prefix)`
Выводит все возможные пути к полям в JSON структуре.

### JsonPathFinder

#### `extractJsonFromText(String text)`
Извлекает JSON строку из текста. Ищет JSON после "ResponseBody: " или в фигурных скобках.

#### `findFieldPaths(Object obj, String fieldName, String currentPath)`
Находит все пути к указанному полю в JSON структуре. Возвращает список путей.

#### `getValueByPath(JSONObject json, String path)`
Получает значение по пути к полю. Поддерживает сложные пути с массивами и вложенными объектами.
