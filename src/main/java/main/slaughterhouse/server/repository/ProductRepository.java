package main.slaughterhouse.server.repository;

import main.slaughterhouse.domain.Product;
import main.slaughterhouse.domain.TrayUsage;

import java.util.List;
import java.util.Optional;

/**
 * Access to the products in the slaughterhouse, used by the web API.
 *
 * Products can use parts from multiple trays.
 * The quantity taken from each tray is registered without tracking
 * individual part ids.
 */
public interface ProductRepository
{
  //Create

  /**
   * Saves a new product and its tray usages.
   * If its id is 0 the database chooses one.
   *
   * @param product the product to save, with packed time set
   * @param trays the trays and the number of parts used from each
   * @return the saved product, with its id
   */
  Product createProduct(Product product, List<TrayUsage> trays);

  //Read

  /**
   * @param id the id of the product
   * @return the product, or empty if no product has that id
   */
  Optional<Product> findProductById(int id);

  /**
   * Returns the number of parts already used from a tray
   * in registered products.
   *
   * @param trayId the id of the tray
   * @return the total number of parts used from the tray
   */
  int countUsedPartsByTrayId(int trayId);
}