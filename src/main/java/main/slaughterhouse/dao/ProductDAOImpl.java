package main.slaughterhouse.dao;

import com.google.type.DateTime;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.HalfAnimalProduct;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Product;
import main.slaughterhouse.domain.ProductCategory;
import main.slaughterhouse.domain.RepackProduct;
import main.slaughterhouse.domain.TrayUsage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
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
 * A product is stored in product (shared columns) plus one subtype table:
 * half_animal_product or repack_product. Destinations are stored once in the
 * destination table, which gets a new row the first time a name is used.
 * <p>
 * A recalled product is locked by the database: changing or deleting it, its
 * tray links or the parts in its trays fails with SQLState 23001.
 */
public class ProductDAOImpl implements ProductDAO
{
  // Every read goes through this, so the columns look like one flat product row.
  private static final String SELECT_PRODUCT = "SELECT pr.product_id, pr.product_category, "
      + "pr.packed_time, pr.recalled_at, pr.recall_reason, d.name AS destination, "
      + "h.animal_type, r.part_type, r.quantity "
      + "FROM product pr "
      + "LEFT JOIN destination d ON d.destination_id = pr.destination_id "
      + "LEFT JOIN half_animal_product h ON h.product_id = pr.product_id "
      + "LEFT JOIN repack_product r ON r.product_id = pr.product_id ";

  private final DatabaseConnection database;

  public ProductDAOImpl(DatabaseConnection database)
  {
    this.database = database;
  }

  /**
   * Inserts the product, its subtype row and its tray links in one transaction.
   * Product's id is final, so a generated id is only returned.
   */
  @Override
  public int create(Product product) throws SQLException
  {
    String sql = "INSERT INTO product (product_id, product_category, packed_time, "
        + "destination_id, recalled_at, recall_reason) VALUES ("
        + idOrGenerated("product", "product_id") + ", ?, ?, ?, ?, ?) RETURNING product_id";

    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);
      try
      {
        int productId;
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
          setIdOrGenerate(statement, 1, product.getProductId());
          statement.setString(2, product.getProductCategory().name());
          statement.setTimestamp(3, toSqlTimestamp(product.getPackedTime()));
          setDestinationId(connection, statement, 4, product.getDestination());
          statement.setTimestamp(5, toSqlTimestamp(product.getRecalledAt()));
          statement.setString(6, product.getRecallReason());
          productId = executeInsertReturningId(statement);
        }

        insertSubtype(connection, productId, product);
        insertTrayLinks(connection, productId, product);
        connection.commit();
        return productId;
      }
      catch (SQLException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }

  /**
   * Creates a product using a specified quantity of parts from each tray.
   * All inserts and availability checks are performed in one transaction.
   */
  @Override
  public int create(Product product, List<TrayUsage> trays) throws SQLException
  {
    if (product == null || trays == null || trays.isEmpty())
    {
      throw new IllegalArgumentException("Product and trays are required");
    }

    String sql = "INSERT INTO product (product_id, product_category, packed_time, "
        + "destination_id, recalled_at, recall_reason) VALUES ("
        + idOrGenerated("product", "product_id")
        + ", ?, ?, ?, ?, ?) RETURNING product_id";

    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);

      try
      {
        // Lock the trays to prevent concurrent packing from using
        // the same available parts.
        for (TrayUsage usage : trays.stream()
            .sorted(java.util.Comparator.comparingInt(TrayUsage::trayId))
            .toList())
        {
          if (usage.trayId() <= 0 || usage.quantity() <= 0)
          {
            throw new IllegalArgumentException(
                "Tray id and quantity must be positive");
          }

          try (PreparedStatement lock = connection.prepareStatement(
              "SELECT tray_id FROM tray WHERE tray_id = ? FOR UPDATE"))
          {
            lock.setInt(1, usage.trayId());

            try (ResultSet resultSet = lock.executeQuery())
            {
              if (!resultSet.next())
              {
                throw new SQLException(
                    "Tray " + usage.trayId() + " does not exist");
              }
            }
          }

          String availabilitySql =
              "SELECT "
                  + "(SELECT COUNT(*) FROM part WHERE tray_id = ?) - "
                  + "(SELECT CASE "
                  + "WHEN COUNT(*) FILTER (WHERE quantity IS NULL) > 0 "
                  + "THEN NULL "
                  + "ELSE COALESCE(SUM(quantity), 0) END "
                  + "FROM product_tray WHERE tray_id = ?)";

          try (PreparedStatement check =
              connection.prepareStatement(availabilitySql))
          {
            check.setInt(1, usage.trayId());
            check.setInt(2, usage.trayId());

            try (ResultSet resultSet = check.executeQuery())
            {
              resultSet.next();
              int available = resultSet.getInt(1);

              if (resultSet.wasNull())
              {
                throw new SQLException(
                    "Tray " + usage.trayId()
                        + " has existing product links with unknown quantities");
              }

              if (usage.quantity() > available)
              {
                throw new SQLException(
                    "Tray " + usage.trayId()
                        + " only has " + available + " available parts");
              }
            }
          }
        }

        int productId;

        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
          setIdOrGenerate(statement, 1, product.getProductId());
          statement.setString(2, product.getProductCategory().name());
          statement.setTimestamp(3, toSqlTimestamp(product.getPackedTime()));
          setDestinationId(connection, statement, 4, product.getDestination());
          statement.setTimestamp(5, toSqlTimestamp(product.getRecalledAt()));
          statement.setString(6, product.getRecallReason());

          productId = executeInsertReturningId(statement);
        }

        insertSubtype(connection, productId, product);

        String traySql =
            "INSERT INTO product_tray (product_id, tray_id, quantity) "
                + "VALUES (?, ?, ?)";

        try (PreparedStatement statement =
            connection.prepareStatement(traySql))
        {
          for (TrayUsage usage : trays)
          {
            statement.setInt(1, productId);
            statement.setInt(2, usage.trayId());
            statement.setInt(3, usage.quantity());
            statement.addBatch();
          }

          statement.executeBatch();
        }

        connection.commit();
        return productId;
      }
      catch (SQLException | RuntimeException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }


  /**
   * Updates the product and its subtype.
   * Preserves quantities for unchanged tray links.
   * Removes old tray links and adds new ones without a known quantity.
   * The product category cannot change.
   */
  @Override
  public void update(Product product) throws SQLException
  {
    String sql = "UPDATE product SET packed_time = ?, destination_id = ?, recalled_at = ?, "
        + "recall_reason = ? WHERE product_id = ?";

    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);

      try
      {
        // Update product information
        try (PreparedStatement statement = connection.prepareStatement(sql))
        {
          statement.setTimestamp(1, toSqlTimestamp(product.getPackedTime()));
          setDestinationId(connection, statement, 2, product.getDestination());
          statement.setTimestamp(3, toSqlTimestamp(product.getRecalledAt()));
          statement.setString(4, product.getRecallReason());
          statement.setInt(5, product.getProductId());
          statement.executeUpdate();
        }

        // Update product subtype
        updateSubtype(connection, product);



        // Find existing tray links
        List<Integer> existingTrayIds = getExistingTrayIds(
            connection, product.getProductId());

        // Delete only tray links that have been removed
        try (PreparedStatement statement = connection.prepareStatement(
            "DELETE FROM product_tray WHERE product_id = ? AND tray_id = ?"))
        {
          for (int trayId : existingTrayIds)
          {
            if (!product.getTrayIds().contains(trayId))
            {
              statement.setInt(1, product.getProductId());
              statement.setInt(2, trayId);
              statement.addBatch();
            }
          }

          statement.executeBatch();
        }

        // Insert only new tray links
        // Existing links and their quantities remain unchanged
        try (PreparedStatement statement = connection.prepareStatement(
            "INSERT INTO product_tray (product_id, tray_id) VALUES (?, ?) "
                + "ON CONFLICT (product_id, tray_id) DO NOTHING"))
        {
          for (int trayId : product.getTrayIds())
          {
            if (!existingTrayIds.contains(trayId))
            {
              statement.setInt(1, product.getProductId());
              statement.setInt(2, trayId);
              statement.addBatch();
            }
          }

          statement.executeBatch();
        }

        connection.commit();
      }
      catch (SQLException | RuntimeException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }


  @Override
  public void delete(int productId) throws SQLException
  {
    // product_tray and subtype rows are removed by ON DELETE CASCADE.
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
            SELECT_PRODUCT + "WHERE pr.product_id = ?"))
    {
      statement.setInt(1, productId);
      List<Product> products = readProducts(connection, statement);
      return products.isEmpty() ? Optional.empty() : Optional.of(products.get(0));
    }
  }

  @Override
  public int countUsedPartsByTrayId(int trayId) throws SQLException
  {
    String sql = "SELECT "
        + "COUNT(*) FILTER (WHERE quantity IS NULL) AS unknown_count, "
        + "COALESCE(SUM(quantity), 0) AS used_count "
        + "FROM product_tray WHERE tray_id = ?";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      statement.setInt(1, trayId);

      try (ResultSet resultSet = statement.executeQuery())
      {
        resultSet.next();

        if (resultSet.getInt("unknown_count") > 0)
        {
          throw new SQLException(
              "Tray " + trayId
                  + " has existing product links with unknown quantities");
        }

        return resultSet.getInt("used_count");
      }
    }
  }

  @Override
  public List<Product> getAll() throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            SELECT_PRODUCT + "ORDER BY pr.product_id"))
    {
      return readProducts(connection, statement);
    }
  }

  @Override
  public List<Product> getProductsByAnimalId(int animalId) throws SQLException
  {
    String sql = SELECT_PRODUCT + "WHERE pr.product_id IN ("
        + "SELECT pt.product_id FROM product_tray pt "
        + "JOIN part p ON p.tray_id = pt.tray_id "
        + "WHERE p.animal_id = ?) ORDER BY pr.product_id";

    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql))
    {
      statement.setInt(1, animalId);
      return readProducts(connection, statement);
    }
  }

  @Override
  public boolean recall(int productId, DateTime recalledAt, String reason) throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            "UPDATE product SET recalled_at = ?, recall_reason = ? "
                + "WHERE product_id = ? AND recalled_at IS NULL"))
    {
      statement.setTimestamp(1, toSqlTimestamp(recalledAt));
      statement.setString(2, reason);
      statement.setInt(3, productId);
      return statement.executeUpdate() == 1;
    }
  }

  @Override
  public List<Product> recallProductsByAnimalId(int animalId, DateTime recalledAt, String reason)
      throws SQLException
  {
    String productsFromAnimal = "SELECT pt.product_id FROM product_tray pt "
        + "JOIN part p ON p.tray_id = pt.tray_id WHERE p.animal_id = ?";

    try (Connection connection = database.getConnection())
    {
      connection.setAutoCommit(false);
      try
      {
        try (PreparedStatement statement = connection.prepareStatement(
            "UPDATE product SET recalled_at = ?, recall_reason = ? "
                + "WHERE recalled_at IS NULL AND product_id IN (" + productsFromAnimal + ")"))
        {
          statement.setTimestamp(1, toSqlTimestamp(recalledAt));
          statement.setString(2, reason);
          statement.setInt(3, animalId);
          statement.executeUpdate();
        }

        List<Product> products;
        try (PreparedStatement statement = connection.prepareStatement(
            SELECT_PRODUCT + "WHERE pr.product_id IN (" + productsFromAnimal + ") "
                + "ORDER BY pr.product_id"))
        {
          statement.setInt(1, animalId);
          products = readProducts(connection, statement);
        }

        connection.commit();
        return products;
      }
      catch (SQLException e)
      {
        connection.rollback();
        throw e;
      }
    }
  }

  @Override
  public List<Product> getRecalled() throws SQLException
  {
    try (Connection connection = database.getConnection();
        PreparedStatement statement = connection.prepareStatement(
            SELECT_PRODUCT + "WHERE pr.recalled_at IS NOT NULL "
                + "ORDER BY pr.recalled_at DESC, pr.product_id"))
    {
      return readProducts(connection, statement);
    }
  }

  private void insertSubtype(Connection connection, int productId, Product product)
      throws SQLException
  {
    if (product instanceof HalfAnimalProduct)
    {
      try (PreparedStatement statement = connection.prepareStatement(
          "INSERT INTO half_animal_product (product_id, animal_type) VALUES (?, ?)"))
      {
        statement.setInt(1, productId);
        statement.setString(2, ((HalfAnimalProduct) product).getAnimalType().name());
        statement.executeUpdate();
      }
    }
    else if (product instanceof RepackProduct)
    {
      RepackProduct repack = (RepackProduct) product;
      try (PreparedStatement statement = connection.prepareStatement(
          "INSERT INTO repack_product (product_id, part_type, quantity) VALUES (?, ?, ?)"))
      {
        statement.setInt(1, productId);
        statement.setString(2, repack.getPartType().name());
        statement.setInt(3, repack.getQuantity());
        statement.executeUpdate();
      }
    }
    else
    {
      throw new IllegalArgumentException("Unknown product type: " + product.getClass());
    }
  }

  private void updateSubtype(Connection connection, Product product) throws SQLException
  {
    if (product instanceof HalfAnimalProduct)
    {
      try (PreparedStatement statement = connection.prepareStatement(
          "UPDATE half_animal_product SET animal_type = ? WHERE product_id = ?"))
      {
        statement.setString(1, ((HalfAnimalProduct) product).getAnimalType().name());
        statement.setInt(2, product.getProductId());
        statement.executeUpdate();
      }
    }
    else if (product instanceof RepackProduct)
    {
      RepackProduct repack = (RepackProduct) product;
      try (PreparedStatement statement = connection.prepareStatement(
          "UPDATE repack_product SET part_type = ?, quantity = ? WHERE product_id = ?"))
      {
        statement.setString(1, repack.getPartType().name());
        statement.setInt(2, repack.getQuantity());
        statement.setInt(3, repack.getProductId());
        statement.executeUpdate();
      }
    }
    else
    {
      throw new IllegalArgumentException("Unknown product type: " + product.getClass());
    }
  }

  /**
   * Sets the id of the destination with that name, creating the destination
   * first if it is new. A null name sets NULL.
   */
  private void setDestinationId(Connection connection, PreparedStatement statement, int index,
      String destination) throws SQLException
  {
    if (destination == null)
    {
      statement.setNull(index, Types.INTEGER);
      return;
    }

    // DO UPDATE (not DO NOTHING) so RETURNING also gives the id of an existing row.
    try (PreparedStatement upsert = connection.prepareStatement(
        "INSERT INTO destination (name) VALUES (?) "
            + "ON CONFLICT (name) DO UPDATE SET name = EXCLUDED.name RETURNING destination_id"))
    {
      upsert.setString(1, destination);
      try (ResultSet resultSet = upsert.executeQuery())
      {
        resultSet.next();
        statement.setInt(index, resultSet.getInt("destination_id"));
      }
    }
  }

  private List<Integer> getExistingTrayIds(Connection connection, int productId)
      throws SQLException
  {
    List<Integer> trayIds = new ArrayList<>();

    try (PreparedStatement statement = connection.prepareStatement(
        "SELECT tray_id FROM product_tray WHERE product_id = ?"))
    {
      statement.setInt(1, productId);

      try (ResultSet resultSet = statement.executeQuery())
      {
        while (resultSet.next())
        {
          trayIds.add(resultSet.getInt("tray_id"));
        }
      }
    }

    return trayIds;
  }

  private void insertTrayLinks(Connection connection, int productId, Product product)
      throws SQLException
  {
    try (PreparedStatement statement = connection.prepareStatement(
        "INSERT INTO product_tray (product_id, tray_id) VALUES (?, ?)"))
    {
      for (int trayId : product.getTrayIds())
      {
        statement.setInt(1, productId);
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
        Timestamp recalledAt = resultSet.getTimestamp("recalled_at");
        if (recalledAt != null)
        {
          product.recall(toDateTime(recalledAt), resultSet.getString("recall_reason"));
        }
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