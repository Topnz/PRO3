package main.slaughterhouse.dao;

import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Tray;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static main.slaughterhouse.dao.DatabaseConnection.executeInsertReturningId;
import static main.slaughterhouse.dao.DatabaseConnection.idOrGenerated;
import static main.slaughterhouse.dao.DatabaseConnection.setIdOrGenerate;

public class TrayDAOImpl implements TrayDAO
{
  private final DatabaseConnection database;
  private final PartDAOImpl partDAO;

  public TrayDAOImpl(DatabaseConnection database, PartDAOImpl partDAO)
  {
    this.database = database;
    this.partDAO = partDAO;
  }

  /**
   * Inserts the tray and assigns any parts it already holds to it.
   * The parts themselves must already exist (see {@link PartDAO#create}).
   * Tray has no id setter, so a generated id is only returned.
   */
  @Override
  public int create(Tray tray) throws SQLException
  {
    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);
      try
      {
        int trayId;
        try (PreparedStatement statement = connection.prepareStatement(
            "INSERT INTO tray (tray_id, max_weight, part_type) "
                + "VALUES (" + idOrGenerated("tray", "tray_id") + ", ?, ?) RETURNING tray_id"))
        {
          setIdOrGenerate(statement, 1, tray.getTrayId());
          statement.setFloat(2, tray.getMaxWeight());
          statement.setString(3, tray.getPartType().name());
          trayId = executeInsertReturningId(statement);
        }

        for (Part part : tray.getParts())
        {
          setPartTray(connection, part.getPartId(), trayId);
        }

        connection.commit();
        return trayId;
      }
      catch (SQLException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }

  @Override
  public void update(Tray tray) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "UPDATE tray SET max_weight = ?, part_type = ? WHERE tray_id = ?"))
    {
      statement.setFloat(1, tray.getMaxWeight());
      statement.setString(2, tray.getPartType().name());
      statement.setInt(3, tray.getTrayId());
      statement.executeUpdate();
    }
  }

  @Override
  public void delete(int trayId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM tray WHERE tray_id = ?"))
    {
      statement.setInt(1, trayId);
      statement.executeUpdate();
    }
  }

  @Override
  public Optional<Tray> getById(int trayId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "SELECT * FROM tray WHERE tray_id = ?"))
    {
      statement.setInt(1, trayId);
      List<Tray> trays = readTrays(connection, statement);
      return trays.isEmpty() ? Optional.empty() : Optional.of(trays.get(0));
    }
  }

  @Override
  public List<Tray> getAll() throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement("SELECT * FROM tray"))
    {
      return readTrays(connection, statement);
    }
  }

  @Override
  public List<Tray> getTraysByPartType(PartType partType) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "SELECT * FROM tray WHERE part_type = ?"))
    {
      statement.setString(1, partType.name());
      return readTrays(connection, statement);
    }
  }

  @Override
  public List<Tray> getAllWithIds(List<Integer> trayIds) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "SELECT * FROM tray WHERE tray_id = ANY (?)"))
    {
      Array idArray = connection.createArrayOf("integer", trayIds.toArray());
      statement.setArray(1, idArray);
      return readTrays(connection, statement);
    }
  }

  @Override
  public void addPartToTray(int trayId, int partId) throws SQLException
  {
    try (Connection connection = database.getConnection())
    {
      setPartTray(connection, partId, trayId);
    }
  }

  @Override
  public boolean addPartToTrayIfItFits(int trayId, int partId) throws SQLException
  {
    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);
      try
      {
        boolean fits;
        // FOR UPDATE on the tray row makes concurrent calls for the same tray wait.
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT t.max_weight >= "
                + "(SELECT COALESCE(SUM(p.part_weight), 0) FROM part p "
                + "WHERE p.tray_id = t.tray_id AND p.part_id <> ?) "
                + "+ (SELECT part_weight FROM part WHERE part_id = ?) AS fits "
                + "FROM tray t WHERE t.tray_id = ? FOR UPDATE"))
        {
          statement.setInt(1, partId);
          statement.setInt(2, partId);
          statement.setInt(3, trayId);
          try (ResultSet resultSet = statement.executeQuery())
          {
            if (!resultSet.next())
            {
              throw new SQLException("No tray with id " + trayId);
            }
            fits = resultSet.getBoolean("fits");
          }
        }

        if (fits)
        {
          setPartTray(connection, partId, trayId);
        }
        connection.commit();
        return fits;
      }
      catch (SQLException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }

  @Override
  public void removePartFromTray(int trayId, int partId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "UPDATE part SET tray_id = NULL WHERE part_id = ? AND tray_id = ?"))
    {
      statement.setInt(1, partId);
      statement.setInt(2, trayId);
      statement.executeUpdate();
    }
  }

  private void setPartTray(Connection connection, int partId, int trayId) throws SQLException
  {
    try (PreparedStatement statement = connection.prepareStatement(
        "UPDATE part SET tray_id = ? WHERE part_id = ?"))
    {
      statement.setInt(1, trayId);
      statement.setInt(2, partId);
      if (statement.executeUpdate() == 0)
      {
        throw new SQLException("No part with id " + partId);
      }
    }
  }

  private List<Tray> readTrays(Connection connection, PreparedStatement statement)
      throws SQLException
  {
    List<Tray> trays = new ArrayList<>();

    try (ResultSet resultSet = statement.executeQuery())
    {
      while (resultSet.next())
      {
        trays.add(new Tray(
            resultSet.getInt("tray_id"),
            resultSet.getFloat("max_weight"),
            PartType.valueOf(resultSet.getString("part_type"))));
      }
    }

    for (Tray tray : trays)
    {
      for (Part part : partDAO.getPartsByTrayId(connection, tray.getTrayId()))
      {
        tray.addPart(part);
      }
    }

    return trays;
  }
}