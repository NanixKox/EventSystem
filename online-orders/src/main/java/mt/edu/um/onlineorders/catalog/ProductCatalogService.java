package mt.edu.um.onlineorders.catalog;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import mt.edu.um.onlineorders.inventory.InventoryService;
import mt.edu.um.onlineorders.notifications.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductCatalogService {

    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;

    public ProductCatalogService(ProductRepository productRepository, InventoryService inventoryService,
            NotificationService notificationService) {
        this.productRepository = productRepository;
        this.inventoryService = inventoryService;
        this.notificationService = notificationService;
    }

    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream().map(ProductResponse::from).toList();
    }

    public Optional<ProductResponse> findByProductCode(String productCode) {
        return productRepository.findByProductCode(productCode).map(ProductResponse::from);
    }

    @Transactional
    public ProductResponse upsert(UpsertProductRequest request) {
        ProductEntity entity = productRepository.findByProductCode(request.productCode())
                .orElseGet(ProductEntity::new);
        entity.setProductCode(request.productCode());
        entity.setName(request.name());
        entity.setDescription(request.description());
        entity.setPrice(request.price());
        entity.setDefaultInventory(request.defaultInventory());
        entity.setUpdatedAt(Instant.now());
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        ProductEntity saved = productRepository.save(entity);

        // Wersja event-driven: kafkaTemplate.send("catalog.product.updated.v1", ...)
        // Monolit: bezposrednie wywolania zainteresowanych serwisow (dawni konsumenci zdarzenia).
        inventoryService.syncCatalog(saved.getProductCode(), saved.getDefaultInventory());
        notificationService.store("PRODUCT_UPDATED", saved.getProductCode(),
                "Product " + saved.getProductCode() + " updated to price " + saved.getPrice());

        return ProductResponse.from(saved);
    }
}
