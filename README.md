# Парсер текста в JSON на Java

Эта программа преобразует текстовый файл в JSON структуру и позволяет получать значения по путям к полям.

## Структура проекта

- `TextToJsonParser.java` - основной класс с логикой парсинга
- `Potter.txt` - исходный текстовый файл
- `pom.xml` - конфигурация Maven с зависимостями

## Зависимости

Проект использует библиотеку `org.json` для работы с JSON.

## Компиляция и запуск

### С Maven:
```bash
mvn compile
mvn exec:java -Dexec.mainClass="TextToJsonParser"
```

### Без Maven (если библиотека json.jar в classpath):
```bash
javac -cp ".:json-20231013.jar" TextToJsonParser.java
java -cp ".:json-20231013.jar" TextToJsonParser
```

## Использование

Программа автоматически:
1. Читает файл `Potter.txt`
2. Парсит его в JSON структуру
3. Выводит полную JSON структуру
4. Показывает все возможные пути к полям
5. Демонстрирует поиск значений по путям

## Примеры путей к полям

- `title` - заголовок
- `books[0].name` - название первой книги
- `books[0].year` - год первой книги
- `books[0].number` - номер первой книги
- `books[1].name` - название второй книги
- и т.д.

## Методы API

### `parseTextToJson(String text)`
Преобразует текст в JSONObject.

### `getValueByPath(JSONObject json, String path)`
Получает значение по пути к полю. Поддерживает:
- Простые пути: `"title"`
- Пути с массивами: `"books[0].name"`
- Вложенные пути: `"books[1].year"`

### `printFieldPaths(Object obj, String prefix)`
Выводит все возможные пути к полям в JSON структуре.
