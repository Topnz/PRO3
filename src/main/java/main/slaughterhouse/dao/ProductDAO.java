package main.slaughterhouse.dao;

import main.slaughterhouse.domain.Product;

import java.sql.SQLException;
import java.util.List;

public interface ProductDAO extends DAO<Product>
{
  /**
   * @return every product containing a tray that holds a part from the given animal.
   */
  List<Product> getProductsByAnimalId(int animalId) throws SQLException;
}