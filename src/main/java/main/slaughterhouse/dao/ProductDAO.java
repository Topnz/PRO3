package main.slaughterhouse.dao;

import com.google.type.DateTime;
import main.slaughterhouse.domain.Product;
import main.slaughterhouse.domain.TrayUsage;

import java.sql.SQLException;
import java.util.List;

public interface ProductDAO extends DAO<Product>
{
  //Create

  /**
   * Creates a product and registers how many parts are used from each tray.
   * The product and its tray usages must be saved in one transaction.
   *
   * @param product the product to save
   * @param trays the trays and quantities used
   * @return the id of the created product
   */
  int create(Product product, List<TrayUsage> trays) throws SQLException;

  //Read

  /**
   * Returns the total number of parts already used from a tray.
   *
   * @param trayId the id of the tray
   * @return the number of parts already used
   */
  int countUsedPartsByTrayId(int trayId) throws SQLException;
  /**
   * @return every product containing a tray that holds a part from the given animal.
   */
  List<Product> getProductsByAnimalId(int animalId) throws SQLException;

  /**
   * Marks one product as recalled. A product that is already recalled keeps
   * its first recall time and reason.
   *
   * @param reason why it is recalled - may be null
   * @return true if the product was recalled now, false if it does not exist
   *     or was already recalled
   */
  boolean recall(int productId, DateTime recalledAt, String reason) throws SQLException;

  /**
   * Recalls every product containing a part from the given animal, in one
   * transaction. Products that are already recalled keep their first recall.
   *
   * @return every product from the animal, now all recalled
   */
  List<Product> recallProductsByAnimalId(int animalId, DateTime recalledAt, String reason)
      throws SQLException;

  /**
   * @return every recalled product, the most recently recalled first
   */
  List<Product> getRecalled() throws SQLException;
}