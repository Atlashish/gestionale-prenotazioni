package com.atlashish.prenotazioni.product;

import com.atlashish.prenotazioni.config.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ProductController {

    public record ProductRequest(
            @NotBlank(message = "Scrivi il nome del prodotto") @Size(max = 80) String name,
            @Size(max = 300, message = "Massimo 300 caratteri") String description,
            @NotNull(message = "Scegli la categoria") Product.Category category,
            @NotNull(message = "Scegli la confezione") Product.Packaging packaging,
            @Size(max = 20, message = "Massimo 20 caratteri") String sizeLabel,
            @Min(value = 0, message = "Il prezzo non può essere negativo") int priceCents,
            boolean inStock,
            boolean active) {
    }

    record ProductView(Long id, String name, String description, Product.Category category,
                       Product.Packaging packaging, String sizeLabel, int priceCents, boolean inStock,
                       boolean active) {
        static ProductView of(Product p) {
            return new ProductView(p.getId(), p.getName(), p.getDescription(), p.getCategory(), p.getPackaging(),
                    p.getSizeLabel(), p.getPriceCents(), p.isInStock(), p.isActive());
        }
    }

    private final ProductRepository products;

    ProductController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping("/api/public/products")
    List<ProductView> onSale() {
        return products.findByActiveTrueOrderByCategoryAscNameAsc().stream().map(ProductView::of).toList();
    }

    @GetMapping("/api/admin/products")
    List<ProductView> all() {
        return products.findAllByOrderByActiveDescCategoryAscNameAsc().stream().map(ProductView::of).toList();
    }

    @PostMapping("/api/admin/products")
    @ResponseStatus(HttpStatus.CREATED)
    ProductView create(@Valid @RequestBody ProductRequest request) {
        return ProductView.of(products.save(new Product(request)));
    }

    @PutMapping("/api/admin/products/{id}")
    @Transactional
    ProductView update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        Product product = products.findById(id).orElseThrow(() -> ApiException.notFound("Prodotto non trovato."));
        product.update(request);
        return ProductView.of(product);
    }
}
