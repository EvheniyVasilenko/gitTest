/**
 * Пример сравнения производительности разных версий JsonExtractor.
 * 
 * Запуск: java PerformanceComparison
 */
public class PerformanceComparison {
    
    private static final String TEST_MESSAGE = 
        "ResponseBody: \"{\\\"offers\\\":[{\\\"price\\\":{\\\"currency\\\":\\\"RUB\\\",\\\"surgeRatio\\\":1.0,\\\"totalPrice\\\":\\\"36\\\",\\\"totalPriceWithVat\\\":\\\"43.2\\\",\\\"basePrice\\\":\\\"36\\\"},\\\"pickupIntervalDto\\\":{\\\"from\\\":\\\"2025-12-08T16:32:27.145356+00:00\\\",\\\"to\\\":\\\"2025-12-08T17:03:05.145356+00:00\\\"},\\\"deliveryIntervalDto\\\":{\\\"from\\\":\\\"2025-12-08T16:32:27.145356+00:00\\\",\\\"to\\\":\\\"2025-12-08T17:18:51.145356+00:00\\\"},\\\"payload\\\":\\\"offer-payload-redis/v1/81f945d9311e421bab53c494f34a4482/3\\\",\\\"taxiClass\\\":\\\"express\\\",\\\"description\\\":\\\"express\\\",\\\"offerTtl\\\":\\\"2025-12-08T16:35:27.145356+00:00\\\"}]}\"";
    
    private static final String[] TEST_PATHS = {
        "offers",
        "offers[0]",
        "offers[0].price",
        "offers[0].price.totalPrice",
        "offers[0].price.currency",
        "offers[0].taxiClass"
    };
    
    private static final int ITERATIONS = 10000;
    
    public static void main(String[] args) {
        System.out.println("=== Сравнение производительности JsonExtractor ===\n");
        
        // Тест оригинальной версии (если доступна)
        // testOriginal();
        
        // Тест оптимизированной версии
        testOptimized();
        
        // Тест гибридной версии
        testHybrid();
        
        // Тест версии с JsonPath (если библиотека доступна)
        // testJsonPath();
    }
    
    private static void testOptimized() {
        System.out.println("--- JsonExtractorOptimized ---");
        JsonExtractorOptimized extractor = new JsonExtractorOptimized();
        
        long startTime = System.nanoTime();
        for (int i = 0; i < ITERATIONS; i++) {
            for (String path : TEST_PATHS) {
                extractor.extractJsonValueFromMessage(TEST_MESSAGE, path);
            }
        }
        long endTime = System.nanoTime();
        
        double durationMs = (endTime - startTime) / 1_000_000.0;
        System.out.printf("Время выполнения: %.2f ms\n", durationMs);
        System.out.printf("Среднее время на запрос: %.4f ms\n", durationMs / (ITERATIONS * TEST_PATHS.length));
        System.out.println();
    }
    
    private static void testHybrid() {
        System.out.println("--- JsonExtractorHybrid ---");
        JsonExtractorHybrid extractor = new JsonExtractorHybrid();
        
        // Предзагрузка путей
        extractor.preloadPaths(TEST_PATHS);
        
        long startTime = System.nanoTime();
        for (int i = 0; i < ITERATIONS; i++) {
            for (String path : TEST_PATHS) {
                extractor.extractJsonValueFromMessage(TEST_MESSAGE, path);
            }
        }
        long endTime = System.nanoTime();
        
        double durationMs = (endTime - startTime) / 1_000_000.0;
        System.out.printf("Время выполнения: %.2f ms\n", durationMs);
        System.out.printf("Среднее время на запрос: %.4f ms\n", durationMs / (ITERATIONS * TEST_PATHS.length));
        System.out.println();
    }
    
    private static void testJsonPath() {
        System.out.println("--- JsonExtractorWithJsonPath ---");
        try {
            JsonExtractorWithJsonPath extractor = new JsonExtractorWithJsonPath();
            
            // Предкомпилируем пути
            com.jayway.jsonpath.JsonPath[] compiledPaths = new com.jayway.jsonpath.JsonPath[TEST_PATHS.length];
            for (int i = 0; i < TEST_PATHS.length; i++) {
                compiledPaths[i] = extractor.compilePath(TEST_PATHS[i]);
            }
            
            long startTime = System.nanoTime();
            for (int i = 0; i < ITERATIONS; i++) {
                for (int j = 0; j < TEST_PATHS.length; j++) {
                    extractor.extractJsonValueWithCompiledPath(TEST_MESSAGE, compiledPaths[j]);
                }
            }
            long endTime = System.nanoTime();
            
            double durationMs = (endTime - startTime) / 1_000_000.0;
            System.out.printf("Время выполнения: %.2f ms\n", durationMs);
            System.out.printf("Среднее время на запрос: %.4f ms\n", durationMs / (ITERATIONS * TEST_PATHS.length));
        } catch (NoClassDefFoundError e) {
            System.out.println("Библиотека JsonPath не найдена. Добавьте зависимость для тестирования.");
        }
        System.out.println();
    }
    
    private static void testOriginal() {
        System.out.println("--- JsonExtractor (оригинальная версия) ---");
        JsonExtractor extractor = new JsonExtractor();
        
        long startTime = System.nanoTime();
        for (int i = 0; i < ITERATIONS; i++) {
            for (String path : TEST_PATHS) {
                extractor.extractJsonValueFromMessage(TEST_MESSAGE, path);
            }
        }
        long endTime = System.nanoTime();
        
        double durationMs = (endTime - startTime) / 1_000_000.0;
        System.out.printf("Время выполнения: %.2f ms\n", durationMs);
        System.out.printf("Среднее время на запрос: %.4f ms\n", durationMs / (ITERATIONS * TEST_PATHS.length));
        System.out.println();
    }
}
