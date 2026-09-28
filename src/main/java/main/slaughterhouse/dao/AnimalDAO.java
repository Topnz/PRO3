package main.slaughterhouse.dao;

import main.slaughterhouse.domain.Animal;

import java.sql.SQLException;
import java.util.List;

public interface AnimalDAO extends DAO<Animal>
{
  /**
   * @return every animal that has a part lying in a tray packed into the given product.
   */
  List<Animal> getAnimalsByProductId(int productId) throws SQLException;
}