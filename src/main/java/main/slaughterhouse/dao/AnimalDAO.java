package main.slaughterhouse.dao;

import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;

import java.sql.SQLException;
import java.util.List;

/**
 * All finders return the animals ordered by id. Ranges are inclusive in both ends.
 */
public interface AnimalDAO extends DAO<Animal>
{
  /**
   * @return every animal that has a part lying in a tray packed into the given product.
   */
  List<Animal> getAnimalsByProductId(int productId) throws SQLException;

  /**
   * @param limit the maximum number of animals to return
   * @param offset the number of animals to skip first
   */
  List<Animal> getPage(int limit, int offset) throws SQLException;

  List<Animal> getBySpecies(AnimalType species) throws SQLException;

  /**
   * @param origin the country's name in any case, e.g. "uruguay", or its code, e.g. "UY"
   */
  List<Animal> getByOrigin(String origin) throws SQLException;

  List<Animal> getByWeightRange(float minWeight, float maxWeight) throws SQLException;

  List<Animal> getByArrivalTimeRange(DateTime from, DateTime to) throws SQLException;

  /**
   * Animals without a registration time are never included.
   */
  List<Animal> getByRegistrationTimeRange(DateTime from, DateTime to) throws SQLException;

  List<Animal> getByOriginAndArrivalTimeRange(String origin, DateTime from, DateTime to)
      throws SQLException;

  List<Animal> getBySpeciesAndArrivalTimeRange(AnimalType species, DateTime from, DateTime to)
      throws SQLException;
}
