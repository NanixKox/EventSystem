package mt.edu.um.onlineorders.shipping;

import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    private final ShippingService shippingService;

    public ShipmentController(ShippingService shippingService) {
        this.shippingService = shippingService;
    }

    @GetMapping
    List<ShipmentResponse> allShipments() {
        return shippingService.findAll();
    }

    @PutMapping("/{shipmentId}/cancel")
    ShipmentResponse cancelShipment(@PathVariable Long shipmentId) {
        return shippingService.cancelShipment(shipmentId);
    }
}
