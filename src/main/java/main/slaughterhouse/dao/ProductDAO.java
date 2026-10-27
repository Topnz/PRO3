package main.slaughterhouse.dao;

import com.google.type.DateTime;
import main.slaughterhouse.domain.Product;

import java.sql.SQLException;
import java.util.List;

public interface ProductDAO extends DAO<Product>
{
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