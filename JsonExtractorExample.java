public class JsonExtractorExample {
    
    public static void main(String[] args) {
        JsonExtractor extractor = new JsonExtractor();
        
        String message = "ResponseBody: \"{\\\"offers\\\":[{\\\"price\\\":{\\\"currency\\\":\\\"RUB\\\",\\\"surgeRatio\\\":1.0,\\\"totalPrice\\\":\\\"36\\\",\\\"totalPriceWithVat\\\":\\\"43.2\\\",\\\"basePrice\\\":\\\"36\\\"},\\\"pickupIntervalDto\\\":{\\\"from\\\":\\\"2025-12-08T16:32:27.145356+00:00\\\",\\\"to\\\":\\\"2025-12-08T17:03:05.145356+00:00\\\"},\\\"deliveryIntervalDto\\\":{\\\"from\\\":\\\"2025-12-08T16:32:27.145356+00:00\\\",\\\"to\\\":\\\"2025-12-08T17:18:51.145356+00:00\\\"},\\\"payload\\\":\\\"offer-payload-redis/v1/81f945d9311e421bab53c494f34a4482/3\\\",\\\"taxiClass\\\":\\\"express\\\",\\\"description\\\":\\\"express\\\",\\\"offerTtl\\\":\\\"2025-12-08T16:35:27.145356+00:00\\\"}]}\"";
        
        // Примеры использования:
        
        // 1. Получить весь массив offers
        String offers = extractor.extractJsonValueFromMessage(message, "offers");
        System.out.println("offers: " + offers);
        
        // 2. Получить первый элемент массива offers
        String firstOffer = extractor.extractJsonValueFromMessage(message, "offers[0]");
        System.out.println("offers[0]: " + firstOffer);
        
        // 3. Получить объект price из первого offer
        String price = extractor.extractJsonValueFromMessage(message, "offers[0].price");
        System.out.println("offers[0].price: " + price);
        
        // 4. Получить конкретное поле из price
        String totalPrice = extractor.extractJsonValueFromMessage(message, "offers[0].price.totalPrice");
        System.out.println("offers[0].price.totalPrice: " + totalPrice);
        
        // 5. Получить другие поля
        String currency = extractor.extractJsonValueFromMessage(message, "offers[0].price.currency");
        System.out.println("offers[0].price.currency: " + currency);
        
        String taxiClass = extractor.extractJsonValueFromMessage(message, "offers[0].taxiClass");
        System.out.println("offers[0].taxiClass: " + taxiClass);
    }
}
