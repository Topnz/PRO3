package main.slaughterhouse.server.controller.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.ProductCategory;

import java.util.List;

/**
 * Body of POST /api/products.
 * The database chooses the id, and the service sets the packed time.
 *
 * Repack product:
 * {"productCategory": "REPACK_PRODUCT",
 *  "destination": "Bilka",
 *  "trays": [{"trayId": 101, "quantity": 3}],
 *  "partType": "PORK_HAM",
 *  "quantity": 3}
 */
public record CreateProductRequest(
    @NotNull ProductCategory productCategory,
    @NotBlank String destination,
    @NotEmpty List<@NotNull @Valid ProductTrayRequest> trays,
    AnimalType animalType,
    PartType partType,
    @Positive Integer quantity)
{
}
