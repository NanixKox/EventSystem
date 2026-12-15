package mt.edu.um.onlineorders.inventory;

import java.time.Instant;

public record InventoryResponse(Long id, String productCode, Integer onHand, Instant updatedAt) {

    public static InventoryResponse from(InventoryEntity e) {
        return new InventoryResponse(e.getId(), e.getProductCode(), e.getOnHand(), e.getUpdatedAt());
    }
}
