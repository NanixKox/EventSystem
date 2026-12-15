package mt.edu.um.onlineorders.inventory;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    List<InventoryResponse> allInventory() {
        return inventoryService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InventoryResponse createInventory(@Valid @RequestBody UpsertInventoryRequest request) {
        return inventoryService.upsertInventory(request);
    }

    @PutMapping("/{productCode}/restock/{amount}")
    InventoryResponse restock(@PathVariable String productCode, @PathVariable int amount) {
        return inventoryService.restock(productCode, amount);
    }
}
