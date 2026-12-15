package mt.edu.um.onlineorders.catalog;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(Long id, String productCode, String name, String description, BigDecimal price,
        Integer defaultInventory, Instant updatedAt) {

    public static ProductResponse from(ProductEntity e) {
        return new ProductResponse(e.getId(), e.getProductCode(), e.getName(), e.getDescription(), e.getPrice(),
                e.getDefaultInventory(), e.getUpdatedAt());
    }
}
