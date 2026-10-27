package main.slaughterhouse.dao;

import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;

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

public class PartDAOImpl implements PartDAO
{
  private final DatabaseConnection database;

  public PartDAOImpl(DatabaseConnection database)
  {
    this.database = database;
  }

  /**
   * Part's id is final, so a generated id is only returned - read the part
   * again with getById() to get an object with it.
   */
  @Override
  public int create(Part part) throws SQLException
  {
    String sql = "INSERT INTO part (part_id, animal_id, part_weight, part_type, registration_time, "
        + "tray_id) VALUES (" + idOrGenerated("part", "part_id") + ", ?, ?, ?, ?, ?) "
        + "RETURNING part_id";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      setIdOrGenerate(statement, 1, part.getPartId());
      statement.setInt(2, part.getAnimalId());
      statement.setFloat(3, part.getPartWeight());
      statement.setString(4, part.getPartType().name());
      statement.setTimestamp(5, toSqlTimestamp(part.getRegistrationTime()));
      statement.setObject(6, part.getTrayId(), Types.INTEGER);
      return executeInsertReturningId(statement);
    }
  }

  @Override
  public void update(Part part) throws SQLException
  {
    // Weight is the only mutable field on Part.
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "UPDATE part SET part_weight = ? WHERE part_id = ?"))
    {
      statement.setFloat(1, part.getPartWeight());
      statement.setInt(2, part.getPartId());
      statement.executeUpdate();
    }
  }

  @Override
  public void delete(int partId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM part WHERE part_id = ?"))
    {
      statement.setInt(1, partId);
      statement.executeUpdate();
    }
  }

  @Override
  public Optional<Part> getById(int partId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "SELECT * FROM part WHERE part_id = ?"))
    {
      statement.setInt(1, partId);
      List<Part> parts = readParts(statement);
      return parts.isEmpty() ? Optional.empty() : Optional.of(parts.get(0));
    }
  }

  @Override
  public List<Part> getAll() throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement("SELECT * FROM part"))
    {
      return readParts(statement);
    }
  }

  @Override
  public List<Part> getPartsByAnimalId(int animalId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "SELECT * FROM part WHERE animal_id = ?"))
    {
      statement.setInt(1, animalId);
      return readParts(statement);
    }
  }

  @Override
  public List<Part> getPartsByTrayId(int trayId) throws SQLException
  {
    try (Connection connection = database.getConnection())
    {
      return getPartsByTrayId(connection, trayId);
    }
  }

  List<Part> getPartsByTrayId(Connection connection, int trayId) throws SQLException
  {
    try (PreparedStatement statement = connection.prepareStatement(
        "SELECT * FROM part WHERE tray_id = ?"))
    {
      statement.setInt(1, trayId);
      return readParts(statement);
    }
  }

  private List<Part> readParts(PreparedStatement statement) throws SQLException
  {
    List<Part> parts = new ArrayList<>();

    try (ResultSet resultSet = statement.executeQuery())
    {
      while (resultSet.next())
      {
        Part part = new Part(
            resultSet.getInt("part_id"),
            resultSet.getInt("animal_id"),
            resultSet.getFloat("part_weight"),
            PartType.valueOf(resultSet.getString("part_type")),
            toDateTime(resultSet.getTimestamp("registration_time")));
        part.setTrayId(resultSet.getObject("tray_id", Integer.class));
        parts.add(part);
      }
    }

    return parts;
  }
}