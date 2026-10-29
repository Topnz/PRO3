package main.slaughterhouse.server.service;

import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Product;
import main.slaughterhouse.domain.ProductCategory;
import main.slaughterhouse.domain.TrayUsage;

import java.util.List;
import java.util.Optional;

/**
 * Business logic for products (station 3), between the web API controller
 * and the product repository.
 *
 * Invalid input gives an IllegalArgumentException (HTTP 400),
 * an unknown id a NoSuchElementException (404) and a broken
 * business rule a {@link BusinessRuleException} (409).
 */
public interface ProductServiceInterface
{
  //Create

  /**
   * Creates a product using parts from the specified trays.
   * The service sets the packed time.
   */
  Product createProduct(
      ProductCategory productCategory,
      String destination,
      List<TrayUsage> trays,
      AnimalType animalType,
      PartType partType,
      Integer quantity);

  //Read

  Optional<Product> findProductById(int id);
}