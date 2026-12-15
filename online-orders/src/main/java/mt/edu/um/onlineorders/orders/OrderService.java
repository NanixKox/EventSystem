package mt.edu.um.onlineorders.orders;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stan zamowienia i przejscia miedzy stanami (w wersji event-driven: OrderApplicationService
 * wywolywany z listenerow Kafki). Ten serwis niczego nie wywoluje - robi to OrderProcessingService.
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public List<OrderResponse> findAll() {
        return orderRepository.findAll().stream().map(OrderResponse::from).toList();
    }

    @Transactional
    public OrderEntity createPending(CreateOrderRequest request) {
        OrderEntity entity = new OrderEntity();
        entity.setProductCode(request.productCode());
        entity.setQuantity(request.quantity());
        entity.setCustomerEmail(request.customerEmail());
        entity.setShippingAddress(request.shippingAddress());
        entity.setStatus("CREATED");
        entity.setInventoryStatus("PENDING");
        entity.setShippingStatus("PENDING");
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return orderRepository.save(entity);
    }

    @Transactional
    public OrderEntity markInventoryReserved(Long orderId) {
        OrderEntity order = requireOrder(orderId);
        order.setInventoryStatus("RESERVED");
        order.setStatus("INVENTORY_RESERVED");
        order.setUpdatedAt(Instant.now());
        return order;
    }

    @Transactional
    public OrderEntity markInventoryRejected(Long orderId) {
        OrderEntity order = requireOrder(orderId);
        order.setInventoryStatus("REJECTED");
        order.setStatus("INVENTORY_REJECTED");
        order.setUpdatedAt(Instant.now());
        return order;
    }

    @Transactional
    public OrderEntity markShipped(Long orderId, String shipmentStatus) {
        OrderEntity order = requireOrder(orderId);
        order.setShippingStatus(shipmentStatus);
        order.setStatus("SHIPPED");
        order.setUpdatedAt(Instant.now());
        return order;
    }

    @Transactional
    public OrderEntity markShipmentCancelled(Long orderId) {
        OrderEntity order = requireOrder(orderId);
        order.setShippingStatus("CANCELLED");
        order.setInventoryStatus("RELEASED");
        order.setStatus("CANCELLED");
        order.setUpdatedAt(Instant.now());
        return order;
    }

    private OrderEntity requireOrder(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
