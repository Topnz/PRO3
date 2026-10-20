package main.slaughterhouse.dao;

import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static main.slaughterhouse.dao.DatabaseConnection.executeInsertReturningId;
import static main.slaughterhouse.dao.DatabaseConnection.idOrGenerated;
import static main.slaughterhouse.dao.DatabaseConnection.setIdOrGenerate;
import static main.slaughterhouse.dao.DatabaseConnection.toDateTime;
import static main.slaughterhouse.dao.DatabaseConnection.toSqlTimestamp;

/**
 * The database stores an animal's origin as a country code (animal.origin_code
 * -> country). Animal.getOrigin() holds the country name: names and codes are
 * both accepted when saving, e.g. "Uruguay", "uruguay" or "UY", and the
 * country's name is returned when reading.
 */
public class AnimalDAOImpl implements AnimalDAO
{
  // Every read goes through this, so origin_name is always the country's name.
  private static final String SELECT_ANIMAL = "SELECT a.*, c.name AS origin_name "
      + "FROM animal a LEFT JOIN country c ON c.code = a.origin_code ";

  // Matches a country by name (any case) or by its two-letter code.
  private static final String COUNTRY_MATCHES = "(LOWER(c.name) = LOWER(?) OR c.code = UPPER(?))";

  private final DatabaseConnection database;

  public AnimalDAOImpl(DatabaseConnection database)
  {
    this.database = database;
  }

  /**
   * A generated id is also set on the animal.
   *
   * @throws IllegalArgumentException if the origin is not a known country
   */
  @Override
  public int create(Animal animal) throws SQLException
  {
    String sql = "INSERT INTO animal "
        + "(animal_id, arrival_time, registration_time, species, weight, origin_code) "
        + "VALUES (" + idOrGenerated("animal", "animal_id") + ", ?, ?, ?, ?, ?) "
        + "RETURNING animal_id";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      setIdOrGenerate(statement, 1, animal.getAnimalId());
      statement.setTimestamp(2, toSqlTimestamp(animal.getArrivalTime()));
      setAnimalFields(connection, statement, 3, animal);
      int animalId = executeInsertReturningId(statement);
      animal.setAnimalId(animalId);
      return animalId;
    }
  }

  /**
   * @throws IllegalArgumentException if the origin is not a known country
   */
  @Override
  public void update(Animal animal) throws SQLException
  {
    String sql = "UPDATE animal SET registration_time = ?, species = ?, weight = ?, "
        + "origin_code = ? WHERE animal_id = ?";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      setAnimalFields(connection, statement, 1, animal);
      statement.setInt(5, animal.getAnimalId());
      statement.executeUpdate();
    }
  }

  @Override
  public void delete(int animalId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM animal WHERE animal_id = ?"))
    {
      statement.setInt(1, animalId);
      statement.executeUpdate();
    }
  }

  @Override
  public Optional<Animal> getById(int animalId) throws SQLException
  {
    List<Animal> animals = query(SELECT_ANIMAL + "WHERE a.animal_id = ?", animalId);
    return animals.isEmpty() ? Optional.empty() : Optional.of(animals.get(0));
  }

  @Override
  public List<Animal> getAll() throws SQLException
  {
    return query(SELECT_ANIMAL + "ORDER BY a.animal_id");
  }

  @Override
  public List<Animal> getAnimalsByProductId(int productId) throws SQLException
  {
    return query(SELECT_ANIMAL + "WHERE a.animal_id IN ("
        + "SELECT p.animal_id FROM part p "
        + "JOIN product_tray pt ON pt.tray_id = p.tray_id "
        + "WHERE pt.product_id = ?) ORDER BY a.animal_id", productId);
  }

  @Override
  public List<Animal> getPage(int limit, int offset) throws SQLException
  {
    return query(SELECT_ANIMAL + "ORDER BY a.animal_id LIMIT ? OFFSET ?", limit, offset);
  }

  @Override
  public List<Animal> getBySpecies(AnimalType species) throws SQLException
  {
    return query(SELECT_ANIMAL + "WHERE a.species = ? ORDER BY a.animal_id", species.name());
  }

  @Override
  public List<Animal> getByOrigin(String origin) throws SQLException
  {
    return query(SELECT_ANIMAL + "WHERE " + COUNTRY_MATCHES + " ORDER BY a.animal_id",
        origin, origin);
  }

  @Override
  public List<Animal> getByWeightRange(float minWeight, float maxWeight) throws SQLException
  {
    return query(SELECT_ANIMAL + "WHERE a.weight BETWEEN ? AND ? ORDER BY a.animal_id",
        minWeight, maxWeight);
  }

  @Override
  public List<Animal> getByArrivalTimeRange(DateTime from, DateTime to) throws SQLException
  {
    return query(SELECT_ANIMAL + "WHERE a.arrival_time BETWEEN ? AND ? ORDER BY a.animal_id",
        toSqlTimestamp(from), toSqlTimestamp(to));
  }

  @Override
  public List<Animal> getByRegistrationTimeRange(DateTime from, DateTime to)
      throws SQLException
  {
    // BETWEEN is never true for NULL, so unregistered animals are left out.
    return query(SELECT_ANIMAL + "WHERE a.registration_time BETWEEN ? AND ? "
        + "ORDER BY a.animal_id", toSqlTimestamp(from), toSqlTimestamp(to));
  }

  @Override
  public List<Animal> getByOriginAndArrivalTimeRange(String origin, DateTime from, DateTime to)
      throws SQLException
  {
    return query(SELECT_ANIMAL + "WHERE " + COUNTRY_MATCHES
            + " AND a.arrival_time BETWEEN ? AND ? ORDER BY a.animal_id",
        origin, origin, toSqlTimestamp(from), toSqlTimestamp(to));
  }

  @Override
  public List<Animal> getBySpeciesAndArrivalTimeRange(AnimalType species, DateTime from,
      DateTime to) throws SQLException
  {
    return query(SELECT_ANIMAL + "WHERE a.species = ? "
            + "AND a.arrival_time BETWEEN ? AND ? ORDER BY a.animal_id",
        species.name(), toSqlTimestamp(from), toSqlTimestamp(to));
  }

  /**
   * Runs a SELECT on the animal table with the given parameters in order.
   */
  private List<Animal> query(String sql, Object... parameters) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      for (int i = 0; i < parameters.length; i++)
      {
        statement.setObject(i + 1, parameters[i]);
      }
      return readAnimals(statement);
    }
  }

  private void setAnimalFields(Connection connection, PreparedStatement statement,
      int startIndex, Animal animal) throws SQLException
  {
    statement.setTimestamp(startIndex, toSqlTimestamp(animal.getRegistrationTime()));
    if (animal.getSpecies() == null)
    {
      statement.setNull(startIndex + 1, Types.VARCHAR);
    }
    else
    {
      statement.setString(startIndex + 1, animal.getSpecies().name());
    }
    // Animal uses 0 for "not weighed yet"; the database uses NULL (weight must be > 0).
    if (animal.getWeight() == 0)
    {
      statement.setNull(startIndex + 2, Types.REAL);
    }
    else
    {
      statement.setFloat(startIndex + 2, animal.getWeight());
    }
    statement.setString(startIndex + 3, toCountryCode(connection, animal.getOrigin()));
  }

  /**
   * @return the country code for a country name or code, or null if origin is null
   * @throws IllegalArgumentException if no country matches
   */
  private String toCountryCode(Connection connection, String origin) throws SQLException
  {
    if (origin == null)
    {
      return null;
    }

    try (PreparedStatement statement = connection.prepareStatement(
        "SELECT c.code FROM country c WHERE " + COUNTRY_MATCHES))
    {
      statement.setString(1, origin.trim());
      statement.setString(2, origin.trim());
      try (ResultSet resultSet = statement.executeQuery())
      {
        if (!resultSet.next())
        {
          throw new IllegalArgumentException("Unknown country: " + origin);
        }
        return resultSet.getString("code");
      }
    }
  }

  private List<Animal> readAnimals(PreparedStatement statement) throws SQLException
  {
    List<Animal> animals = new ArrayList<>();

    try (ResultSet resultSet = statement.executeQuery())
    {
      while (resultSet.next())
      {
        Animal animal = new Animal();
        animal.setArrivalTime(toDateTime(resultSet.getTimestamp("arrival_time")));
        animal.setAnimalId(resultSet.getInt("animal_id"));
        animal.setRegistrationTime(toDateTime(resultSet.getTimestamp("registration_time")));
        String species = resultSet.getString("species");
        animal.setSpecies(species == null ? null : AnimalType.valueOf(species));
        animal.setWeight(resultSet.getFloat("weight")); // NULL is read as 0
        animal.setOrigin(resultSet.getString("origin_name"));
        animals.add(animal);
      }
    }

    return animals;
  }
}
