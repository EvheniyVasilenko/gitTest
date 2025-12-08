# Оптимизация JsonExtractor

Представлены несколько оптимизированных версий для работы с вложенными JSON путями.

## Варианты оптимизации

### 1. JsonExtractorWithJsonPath (Рекомендуется)
**Использует библиотеку Jayway JsonPath**

**Преимущества:**
- ✅ Самая производительная библиотека для JSON path
- ✅ Поддержка стандартного синтаксиса JsonPath
- ✅ Предкомпилированные пути для максимальной производительности
- ✅ Поддержка сложных запросов (фильтры, wildcards)
- ✅ Активно поддерживается и оптимизируется

**Зависимости:**
```xml
<!-- Maven -->
<dependency>
    <groupId>com.jayway.jsonpath</groupId>
    <artifactId>json-path</artifactId>
    <version>2.9.0</version>
</dependency>
```

```gradle
// Gradle
implementation 'com.jayway.jsonpath:json-path:2.9.0'
```

**Пример использования:**
```java
JsonExtractorWithJsonPath extractor = new JsonExtractorWithJsonPath();

// Простое использование
String price = extractor.extractJsonValueFromMessage(message, "offers[0].price");

// С предкомпилированным путем (для частых запросов)
JsonPath compiledPath = extractor.compilePath("offers[0].price.totalPrice");
String totalPrice = extractor.extractJsonValueWithCompiledPath(message, compiledPath);
```

**Синтаксис JsonPath:**
- `offers[0].price` - первый элемент массива
- `$.offers[0].price.totalPrice` - с префиксом $
- `$.offers[*].price` - все цены из всех offers
- `$.offers[?(@.taxiClass == 'express')]` - фильтрация

---

### 2. JsonExtractorHybrid
**Гибридная версия с кэшированием**

**Преимущества:**
- ✅ Кэширование парсинга JSON объектов
- ✅ Предкомпилированные пути (Thread-safe)
- ✅ Не требует дополнительных зависимостей
- ✅ Оптимизирована для высоконагруженных сценариев

**Пример использования:**
```java
JsonExtractorHybrid extractor = new JsonExtractorHybrid();

// Предзагрузка часто используемых путей
extractor.preloadPaths("offers[0].price", "offers[0].price.totalPrice");

String price = extractor.extractJsonValueFromMessage(message, "offers[0].price");
```

---

### 3. JsonExtractorOptimized
**Оптимизированная версия с регулярными выражениями**

**Преимущества:**
- ✅ Использует предкомпилированные регулярные выражения
- ✅ Кэширование парсинга JSON
- ✅ Не требует дополнительных зависимостей
- ✅ Более эффективный парсинг пути

**Пример использования:**
```java
JsonExtractorOptimized extractor = new JsonExtractorOptimized();
String price = extractor.extractJsonValueFromMessage(message, "offers[0].price");
```

---

## Сравнение производительности

| Версия | Скорость | Память | Зависимости | Сложные запросы |
|--------|----------|--------|-------------|-----------------|
| **JsonExtractorWithJsonPath** | ⭐⭐⭐⭐⭐ | Средняя | JsonPath | ✅ Да |
| **JsonExtractorHybrid** | ⭐⭐⭐⭐ | Высокая | Нет | ❌ Нет |
| **JsonExtractorOptimized** | ⭐⭐⭐ | Низкая | Нет | ❌ Нет |
| Оригинальная | ⭐⭐ | Низкая | Нет | ❌ Нет |

## Рекомендации

1. **Для новых проектов**: Используйте `JsonExtractorWithJsonPath` - это стандарт индустрии
2. **Если нельзя добавить зависимости**: Используйте `JsonExtractorHybrid` для лучшей производительности
3. **Для простых случаев**: `JsonExtractorOptimized` - хороший компромисс

## Дополнительные оптимизации

### Для JsonExtractorWithJsonPath:
```java
// Предкомпилируйте пути один раз при инициализации
JsonPath pricePath = JsonPath.compile("$.offers[0].price");
JsonPath totalPricePath = JsonPath.compile("$.offers[0].price.totalPrice");

// Используйте в цикле
for (String message : messages) {
    String price = extractor.extractJsonValueWithCompiledPath(message, pricePath);
}
```

### Для JsonExtractorHybrid:
```java
// Предзагрузите все пути при старте приложения
extractor.preloadPaths(
    "offers[0].price",
    "offers[0].price.totalPrice",
    "offers[0].taxiClass"
);
```
