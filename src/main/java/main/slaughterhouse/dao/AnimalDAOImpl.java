package main.slaughterhouse.dao;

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

import static main.slaughterhouse.dao.DatabaseConnection.toDateTime;
import static main.slaughterhouse.dao.DatabaseConnection.toSqlTimestamp;

public class AnimalDAOImpl implements AnimalDAO
{
  private final DatabaseConnection database;

  public AnimalDAOImpl(DatabaseConnection database)
  {
    this.database = database;
  }

  @Override
  public void create(Animal animal) throws SQLException
  {
    String sql = "INSERT INTO animal "
        + "(animal_id, arrival_time, registration_time, species, weight, origin) "
        + "VALUES (?, ?, ?, ?, ?, ?)";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      statement.setInt(1, animal.getAnimalId());
      statement.setTimestamp(2, toSqlTimestamp(animal.getArrivalTime()));
      setAnimalFields(statement, 3, animal);
      statement.executeUpdate();
    }
  }

  @Override
  public void update(Animal animal) throws SQLException
  {
    String sql = "UPDATE animal SET registration_time = ?, species = ?, weight = ?, origin = ? "
        + "WHERE animal_id = ?";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      setAnimalFields(statement, 1, animal);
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
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "SELECT * FROM animal WHERE animal_id = ?"))
    {
      statement.setInt(1, animalId);
      List<Animal> animals = readAnimals(statement);
      return animals.isEmpty() ? Optional.empty() : Optional.of(animals.get(0));
    }
  }

  @Override
  public List<Animal> getAll() throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement("SELECT * FROM animal"))
    {
      return readAnimals(statement);
    }
  }

  @Override
  public List<Animal> getAnimalsByProductId(int productId) throws SQLException
  {
    String sql = "SELECT DISTINCT a.* FROM animal a "
        + "JOIN part p ON p.animal_id = a.animal_id "
        + "JOIN product_tray pt ON pt.tray_id = p.tray_id "
        + "WHERE pt.product_id = ?";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      statement.setInt(1, productId);
      return readAnimals(statement);
    }
  }

  private void setAnimalFields(PreparedStatement statement, int startIndex, Animal animal)
      throws SQLException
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
    statement.setFloat(startIndex + 2, animal.getWeight());
    statement.setString(startIndex + 3, animal.getOrigin());
  }

  private List<Animal> readAnimals(PreparedStatement statement) throws SQLException
  {
    List<Animal> animals = new ArrayList<>();

    try (ResultSet resultSet = statement.executeQuery())
    {
      while (resultSet.next())
      {
        Animal animal = new Animal(toDateTime(resultSet.getTimestamp("arrival_time")));
        animal.setAnimalId(resultSet.getInt("animal_id"));
        animal.setRegistrationTime(toDateTime(resultSet.getTimestamp("registration_time")));
        String species = resultSet.getString("species");
        animal.setSpecies(species == null ? null : AnimalType.valueOf(species));
        animal.setWeight(resultSet.getFloat("weight"));
        animal.setOrigin(resultSet.getString("origin"));
        animals.add(animal);
      }
    }

    return animals;
  }
}