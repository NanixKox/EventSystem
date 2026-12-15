package mt.edu.um.onlineorders.inventory;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final InventoryRepository repository;

    public InventoryService(InventoryRepository repository) {
        this.repository = repository;
    }

    public List<InventoryResponse> findAll() {
        return repository.findAll().stream().map(InventoryResponse::from).toList();
    }

    @Transactional
    public InventoryResponse upsertInventory(UpsertInventoryRequest request) {
        InventoryEntity entity = repository.findByProductCode(request.productCode())
                .orElseGet(InventoryEntity::new);
        entity.setProductCode(request.productCode());
        entity.setOnHand(request.onHand());
        entity.setUpdatedAt(Instant.now());
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        return InventoryResponse.from(repository.save(entity));
    }

    @Transactional
    public InventoryResponse restock(String productCode, int amount) {
        InventoryEntity entity = repository.findByProductCode(productCode)
                .orElseThrow(() -> new InventoryNotFoundException(productCode));
        entity.setOnHand(entity.getOnHand() + amount);
        entity.setUpdatedAt(Instant.now());
        return InventoryResponse.from(entity);
    }

    /** Odpowiednik obslugi OrderCreatedEvent w wersji event-driven. */
    @Transactional
    public ReservationResult reserve(String productCode, int quantity) {
        InventoryEntity entity = repository.findByProductCode(productCode)
                .orElseGet(() -> createEmptyInventory(productCode));
        if (entity.getOnHand() >= quantity) {
            entity.setOnHand(entity.getOnHand() - quantity);
            entity.setUpdatedAt(Instant.now());
            return new ReservationResult(true, entity.getOnHand(), null);
        }
        return new ReservationResult(false, entity.getOnHand(), "INSUFFICIENT_STOCK");
    }

    /** Odpowiednik obslugi ProductUpdatedEvent: domyslny stan ustawiany tylko, gdy magazyn jest pusty. */
    @Transactional
    public void syncCatalog(String productCode, int defaultInventory) {
        InventoryEntity entity = repository.findByProductCode(productCode)
                .orElseGet(() -> createEmptyInventory(productCode));
        if (entity.getOnHand() == null || entity.getOnHand() == 0) {
            entity.setOnHand(defaultInventory);
        }
        entity.setUpdatedAt(Instant.now());
    }

    /** Odpowiednik obslugi ShipmentCancelledEvent: towar wraca na stan. */
    @Transactional
    public void releaseStock(String productCode, int quantity) {
        InventoryEntity entity = repository.findByProductCode(productCode)
                .orElseGet(() -> createEmptyInventory(productCode));
        entity.setOnHand(entity.getOnHand() + quantity);
        entity.setUpdatedAt(Instant.now());
    }

    private InventoryEntity createEmptyInventory(String productCode) {
        InventoryEntity entity = new InventoryEntity();
        entity.setProductCode(productCode);
        entity.setOnHand(0);
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return repository.save(entity);
    }
}
