package mt.edu.um.onlineorders.catalog;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductCatalogService catalogService;

    public ProductController(ProductCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    List<ProductResponse> allProducts() {
        return catalogService.findAll();
    }

    @GetMapping("/{productCode}")
    ProductResponse productByCode(@PathVariable String productCode) {
        return catalogService.findByProductCode(productCode)
                .orElseThrow(() -> new ProductNotFoundException(productCode));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ProductResponse createProduct(@Valid @RequestBody UpsertProductRequest request) {
        return catalogService.upsert(request);
    }

    @PutMapping("/{productCode}")
    ProductResponse updateProduct(@PathVariable String productCode, @Valid @RequestBody UpsertProductRequest request) {
        return catalogService.upsert(new UpsertProductRequest(productCode, request.name(), request.description(),
                request.price(), request.defaultInventory()));
    }
}
