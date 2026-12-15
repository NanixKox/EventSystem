package mt.edu.um.onlineorders.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpsertInventoryRequest(@NotBlank String productCode, @NotNull @Min(0) Integer onHand) {
}
