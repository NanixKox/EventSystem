package mt.edu.um.onlineorders.shipping;

import java.time.Instant;
import java.util.List;
import mt.edu.um.onlineorders.inventory.InventoryService;
import mt.edu.um.onlineorders.notifications.NotificationService;
import mt.edu.um.onlineorders.orders.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShippingService {

    private final ShipmentRepository shipmentRepository;
    private final InventoryService inventoryService;
    private final OrderService orderService;
    private final NotificationService notificationService;

    public ShippingService(ShipmentRepository shipmentRepository, InventoryService inventoryService,
            OrderService orderService, NotificationService notificationService) {
        this.shipmentRepository = shipmentRepository;
        this.inventoryService = inventoryService;
        this.orderService = orderService;
        this.notificationService = notificationService;
    }

    public List<ShipmentResponse> findAll() {
        return shipmentRepository.findAll().stream().map(ShipmentResponse::from).toList();
    }

    /** Odpowiednik obslugi InventoryReservedEvent. */
    @Transactional
    public ShipmentResponse createShipment(Long orderId, String productCode, int quantity, String shippingAddress) {
        ShipmentEntity shipment = new ShipmentEntity();
        shipment.setOrderId(orderId);
        shipment.setShippingAddress(shippingAddress);
        shipment.setProductCode(productCode);
        shipment.setQuantity(quantity);
        shipment.setStatus("CREATED");
        shipment.setCreatedAt(Instant.now());
        shipment.setUpdatedAt(Instant.now());
        ShipmentEntity saved = shipmentRepository.save(shipment);

        notificationService.store("SHIPMENT_CREATED", orderId.toString(),
                "Shipment " + saved.getId() + " created with status " + saved.getStatus());
        return ShipmentResponse.from(saved);
    }

    /**
     * Anulowanie wysylki. Dawniej: ShipmentCancelledEvent obslugiwany osobno przez Inventory
     * (zwrot towaru), Order (status CANCELLED) i Notifications. Teraz: trzy wywolania metod.
     */
    @Transactional
    public ShipmentResponse cancelShipment(Long shipmentId) {
        ShipmentEntity shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ShipmentNotFoundException(shipmentId));
        if ("CANCELLED".equals(shipment.getStatus())) {
            return ShipmentResponse.from(shipment);
        }
        shipment.setStatus("CANCELLED");
        shipment.setUpdatedAt(Instant.now());

        inventoryService.releaseStock(shipment.getProductCode(), shipment.getQuantity());
        orderService.markShipmentCancelled(shipment.getOrderId());
        notificationService.store("SHIPMENT_CANCELLED", shipment.getOrderId().toString(),
                "Shipment " + shipment.getId() + " cancelled and released " + shipment.getQuantity()
                        + " units of " + shipment.getProductCode());

        return ShipmentResponse.from(shipment);
    }
}
