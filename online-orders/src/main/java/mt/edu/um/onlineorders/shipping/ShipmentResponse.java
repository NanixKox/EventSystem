package mt.edu.um.onlineorders.shipping;

import java.time.Instant;

public record ShipmentResponse(Long id, Long orderId, String shippingAddress, String status, Instant createdAt) {

    public static ShipmentResponse from(ShipmentEntity e) {
        return new ShipmentResponse(e.getId(), e.getOrderId(), e.getShippingAddress(), e.getStatus(),
                e.getCreatedAt());
    }
}
