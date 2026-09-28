package main.slaughterhouse.dao;

import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.HalfAnimalProduct;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Product;
import main.slaughterhouse.domain.ProductCategory;
import main.slaughterhouse.domain.RepackProduct;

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

public class ProductDAOImpl implements ProductDAO
{
  private final DatabaseConnection database;

  public ProductDAOImpl(DatabaseConnection database)
  {
    this.database = database;
  }

  /**
   * Inserts the product and links it to its trays in one transaction.
   */
  @Override
  public void create(Product product) throws SQLException
  {
    String sql = "INSERT INTO product (product_id, product_category, packed_time, destination, "
        + "animal_type, part_type, quantity) VALUES (?, ?, ?, ?, ?, ?, ?)";

    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);
      try
      {
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
          statement.setInt(1, product.getProductId());
          statement.setString(2, product.getProductCategory().name());
          setProductFields(statement, 3, product);
          statement.executeUpdate();
        }

        insertTrayLinks(connection, product);
        connection.commit();
      }
      catch (SQLException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }

  /**
   * Updates the product's columns and replaces its tray links.
   */
  @Override
  public void update(Product product) throws SQLException
  {
    String sql = "UPDATE product SET packed_time = ?, destination = ?, animal_type = ?, "
        + "part_type = ?, quantity = ? WHERE product_id = ?";

    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);
      try
      {
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
          setProductFields(statement, 1, product);
          statement.setInt(6, product.getProductId());
          statement.executeUpdate();
        }

        try (PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM product_tray WHERE product_id = ?"))
        {
          statement.setInt(1, product.getProductId());
          statement.executeUpdate();
        }

        insertTrayLinks(connection, product);
        connection.commit();
      }
      catch (SQLException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }

  @Override
  public void delete(int productId) throws SQLException
  {
    // product_tray rows are removed by ON DELETE CASCADE.
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM product WHERE product_id = ?"))
    {
      statement.setInt(1, productId);
      statement.executeUpdate();
    }
  }

  @Override
  public Optional<Product> getById(int productId) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "SELECT * FROM product WHERE product_id = ?"))
    {
      statement.setInt(1, productId);
      List<Product> products = readProducts(connection, statement);
      return products.isEmpty() ? Optional.empty() : Optional.of(products.get(0));
    }
  }

  @Override
  public List<Product> getAll() throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement("SELECT * FROM product"))
    {
      return readProducts(connection, statement);
    }
  }

  @Override
  public List<Product> getProductsByAnimalId(int animalId) throws SQLException
  {
    String sql = "SELECT DISTINCT pr.* FROM product pr "
        + "JOIN product_tray pt ON pt.product_id = pr.product_id "
        + "JOIN part p ON p.tray_id = pt.tray_id "
        + "WHERE p.animal_id = ?";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      statement.setInt(1, animalId);
      return readProducts(connection, statement);
    }
  }

  private void setProductFields(PreparedStatement statement, int startIndex, Product product)
      throws SQLException
  {
    statement.setTimestamp(startIndex, toSqlTimestamp(product.getPackedTime()));
    statement.setString(startIndex + 1, product.getDestination());

    if (product instanceof HalfAnimalProduct)
    {
      HalfAnimalProduct half = (HalfAnimalProduct) product;
      statement.setString(startIndex + 2, half.getAnimalType().name());
      statement.setNull(startIndex + 3, Types.VARCHAR);
      statement.setNull(startIndex + 4, Types.INTEGER);
    }
    else if (product instanceof RepackProduct)
    {
      RepackProduct repack = (RepackProduct) product;
      statement.setNull(startIndex + 2, Types.VARCHAR);
      statement.setString(startIndex + 3, repack.getPartType().name());
      statement.setInt(startIndex + 4, repack.getQuantity());
    }
    else
    {
      throw new IllegalArgumentException("Unknown product type: " + product.getClass());
    }
  }

  private void insertTrayLinks(Connection connection, Product product) throws SQLException
  {
    try (PreparedStatement statement = connection.prepareStatement(
        "INSERT INTO product_tray (product_id, tray_id) VALUES (?, ?)"))
    {
      for (int trayId : product.getTrayIds())
      {
        statement.setInt(1, product.getProductId());
        statement.setInt(2, trayId);
        statement.addBatch();
      }
      statement.executeBatch();
    }
  }

  private List<Product> readProducts(Connection connection, PreparedStatement statement)
      throws SQLException
  {
    List<Product> products = new ArrayList<>();

    try (ResultSet resultSet = statement.executeQuery())
    {
      while (resultSet.next())
      {
        int productId = resultSet.getInt("product_id");
        Product product;

        switch (ProductCategory.valueOf(resultSet.getString("product_category")))
        {
          case HALF_ANIMAL_PRODUCT:
            product = new HalfAnimalProduct(productId,
                AnimalType.valueOf(resultSet.getString("animal_type")));
            break;
          case REPACK_PRODUCT:
            product = new RepackProduct(productId,
                PartType.valueOf(resultSet.getString("part_type")),
                resultSet.getInt("quantity"));
            break;
          default:
            throw new SQLException("Unknown product category for product " + productId);
        }

        product.setPackedTime(toDateTime(resultSet.getTimestamp("packed_time")));
        product.setDestination(resultSet.getString("destination"));
        products.add(product);
      }
    }

    try (PreparedStatement trayStatement = connection.prepareStatement(
        "SELECT tray_id FROM product_tray WHERE product_id = ?"))
    {
      for (Product product : products)
      {
        trayStatement.setInt(1, product.getProductId());
        try (ResultSet resultSet = trayStatement.executeQuery())
        {
          while (resultSet.next())
          {
            product.setTrayId(resultSet.getInt("tray_id"));
          }
        }
      }
    }

    return products;
  }
}