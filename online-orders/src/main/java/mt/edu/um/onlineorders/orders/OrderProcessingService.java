package mt.edu.um.onlineorders.orders;

import mt.edu.um.onlineorders.inventory.InventoryService;
import mt.edu.um.onlineorders.inventory.ReservationResult;
import mt.edu.um.onlineorders.notifications.NotificationService;
import mt.edu.um.onlineorders.shipping.ShipmentResponse;
import mt.edu.um.onlineorders.shipping.ShippingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cala sciezka zamowienia w JEDNYM lancuchu wywolan i JEDNEJ transakcji.
 *
 * Wersja event-driven (5 krokow rozdzielonych w czasie, kazdy w innym serwisie):
 *   Order --OrderCreated--> Inventory --Reserved/Rejected--> Order --Reserved--> Shipping --ShipmentCreated--> Order
 * Monolit: zwykle wywolania metod jedno po drugim, klient dostaje wynik koncowy.
 */
@Service
public class OrderProcessingService {

    private final OrderService orderService;
    private final InventoryService inventoryService;
    private final ShippingService shippingService;
    private final NotificationService notificationService;

    public OrderProcessingService(OrderService orderService, InventoryService inventoryService,
            ShippingService shippingService, NotificationService notificationService) {
        this.orderService = orderService;
        this.inventoryService = inventoryService;
        this.shippingService = shippingService;
        this.notificationService = notificationService;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        // 1. zapis zamowienia (CREATED) - dawniej tu byl zapis do outboxa i zdarzenie OrderCreated
        OrderEntity order = orderService.createPending(request);
        String orderKey = order.getId().toString();
        notificationService.store("ORDER_CREATED", orderKey,
                "Order created for " + order.getCustomerEmail() + " and product " + order.getProductCode());

        // 2. rezerwacja towaru
        ReservationResult reservation = inventoryService.reserve(order.getProductCode(), order.getQuantity());

        if (!reservation.reserved()) {
            order = orderService.markInventoryRejected(order.getId());
            notificationService.store("INVENTORY_REJECTED", orderKey,
                    "Could not reserve inventory for order because " + reservation.reason());
            return OrderResponse.from(order);
        }

        order = orderService.markInventoryReserved(order.getId());
        notificationService.store("INVENTORY_RESERVED", orderKey,
                "Reserved " + order.getQuantity() + " units of " + order.getProductCode());

        // 3. wysylka
        ShipmentResponse shipment = shippingService.createShipment(order.getId(), order.getProductCode(),
                order.getQuantity(), order.getShippingAddress());
        order = orderService.markShipped(order.getId(), shipment.status());

        return OrderResponse.from(order);
    }
}
