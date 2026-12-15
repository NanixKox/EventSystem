package mt.edu.um.onlineorders.orders;

import java.time.Instant;

public record OrderResponse(Long id, String productCode, Integer quantity, String customerEmail,
        String shippingAddress, String status, String inventoryStatus, String shippingStatus, Instant createdAt,
        Instant updatedAt) {

    public static OrderResponse from(OrderEntity e) {
        return new OrderResponse(e.getId(), e.getProductCode(), e.getQuantity(), e.getCustomerEmail(),
                e.getShippingAddress(), e.getStatus(), e.getInventoryStatus(), e.getShippingStatus(),
                e.getCreatedAt(), e.getUpdatedAt());
    }
}
