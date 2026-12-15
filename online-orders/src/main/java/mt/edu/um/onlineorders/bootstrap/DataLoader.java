package mt.edu.um.onlineorders.bootstrap;

import java.math.BigDecimal;
import mt.edu.um.onlineorders.catalog.ProductCatalogService;
import mt.edu.um.onlineorders.catalog.ProductRepository;
import mt.edu.um.onlineorders.catalog.UpsertProductRequest;
import mt.edu.um.onlineorders.notifications.NotificationService;
import mt.edu.um.onlineorders.orders.CreateOrderRequest;
import mt.edu.um.onlineorders.orders.OrderProcessingService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Dane startowe takie same jak w wersji prowadzacego (laczy cztery dawne DataLoadery). */
@Configuration
public class DataLoader {

    @Bean
    @Profile("!test")
    CommandLineRunner demoData(ProductCatalogService catalogService, ProductRepository productRepository,
            NotificationService notificationService, OrderProcessingService orderProcessingService) {
        return args -> {
            if (productRepository.count() == 0) {
                notificationService.store("BOOTSTRAP", "bootstrap", "online-orders started");
                catalogService.upsert(new UpsertProductRequest("SKU-RED-MUG", "Red Mug", "Ceramic coffee mug",
                        new BigDecimal("12.99"), 40));
                catalogService.upsert(new UpsertProductRequest("SKU-BLUE-NOTEBOOK", "Blue Notebook",
                        "A5 notebook for order demos", new BigDecimal("5.49"), 120));
                orderProcessingService.createOrder(new CreateOrderRequest("SKU-RED-MUG", 2, "alice@example.com",
                        "1 Kafka Way, Valletta"));
            }
        };
    }
}
