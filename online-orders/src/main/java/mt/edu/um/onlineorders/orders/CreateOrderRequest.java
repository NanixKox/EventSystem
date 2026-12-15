package mt.edu.um.onlineorders.orders;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateOrderRequest(
        @NotBlank String productCode,
        @NotNull @Min(1) Integer quantity,
        @NotBlank @Email String customerEmail,
        @NotBlank String shippingAddress) {
}
