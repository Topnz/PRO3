package main.slaughterhouse.dao;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Properties;

/**
 * Hands out JDBC connections to the Neon (PostgreSQL) database from a HikariCP pool.
 * <p>
 * Opening a new connection to Neon costs a TLS handshake over the network, so
 * the pool keeps a few open and reuses them. DAOs still call getConnection()
 * and close() as before - close() returns the connection to the pool.
 * Create one DatabaseConnection per program and close it when the program ends.
 * <p>
 * Settings are read from the file db.properties in the project folder
 * same names override the file:
 * <ul>
 *   <li>NEON_DB_URL, e.g. jdbc:postgresql://ep-xxx.eu-central-1.aws.neon.tech/neondb?sslmode=require</li>
 *   <li>NEON_DB_USER</li>
 *   <li>NEON_DB_PASSWORD</li>
 * </ul>
 */
public class DatabaseConnection implements AutoCloseable
{
  public static final Path CONFIG_FILE = Path.of("db.properties");

  // Small on purpose: Neon's free tier allows only a limited number of connections.
  private static final int MAX_POOL_SIZE = 5;

  private final HikariDataSource dataSource;

  public DatabaseConnection(String url, String user, String password)
  {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(url);
    config.setUsername(user);
    config.setPassword(password);
    config.setMaximumPoolSize(MAX_POOL_SIZE);
    config.setPoolName("slaughterhouse");
    this.dataSource = new HikariDataSource(config);
  }

  public static DatabaseConnection fromConfig()
  {
    Properties properties = loadConfigFile();
    return new DatabaseConnection(require("NEON_DB_URL", properties),
        require("NEON_DB_USER", properties), require("NEON_DB_PASSWORD", properties));
  }

  /**
   * @return true if all connection settings are available.
   */
  public static boolean isConfigured()
  {
    Properties properties = loadConfigFile();
    return get("NEON_DB_URL", properties) != null
        && get("NEON_DB_USER", properties) != null
        && get("NEON_DB_PASSWORD", properties) != null;
  }

  /**
   * @return a connection from the pool - close it (try-with-resources) to give it back
   */
  public Connection getConnection() throws SQLException
  {
    return dataSource.getConnection();
  }

  /**
   * Closes all pooled connections.
   */
  @Override
  public void close()
  {
    dataSource.close();
  }

  private static Properties loadConfigFile()
  {
    Properties properties = new Properties();
    if (Files.exists(CONFIG_FILE))
    {
      try (Reader reader = Files.newBufferedReader(CONFIG_FILE))
      {
        properties.load(reader);
      }
      catch (IOException e)
      {
        throw new IllegalStateException("Could not read " + CONFIG_FILE.toAbsolutePath(), e);
      }
    }
    return properties;
  }

  private static String get(String name, Properties properties)
  {
    String value = System.getenv(name);
    if (value == null || value.isBlank())
    {
      value = properties.getProperty(name);
    }
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static String require(String name, Properties properties)
  {
    String value = get(name, properties);
    if (value == null)
    {
      throw new IllegalStateException("Missing " + name + " - set it in "
          + CONFIG_FILE.toAbsolutePath() + " or as an environment variable");
    }
    return value;
  }

  /**
   * SQL for an id value in an INSERT: the given id, or the next generated one
   * if the id is set with {@link #setIdOrGenerate}(..., 0). Use with
   * "RETURNING id_column" to get the id back.
   */
  static String idOrGenerated(String table, String idColumn)
  {
    return "COALESCE(?, nextval(pg_get_serial_sequence('" + table + "', '" + idColumn + "')))";
  }

  /**
   * Sets the parameter for {@link #idOrGenerated}: id 0 means "let the database choose".
   */
  static void setIdOrGenerate(PreparedStatement statement, int index, int id)
      throws SQLException
  {
    if (id == 0)
    {
      statement.setNull(index, Types.INTEGER);
    }
    else
    {
      statement.setInt(index, id);
    }
  }

  /**
   * Runs an INSERT ... RETURNING id_column and returns the id.
   */
  static int executeInsertReturningId(PreparedStatement statement) throws SQLException
  {
    try (ResultSet resultSet = statement.executeQuery())
    {
      resultSet.next();
      return resultSet.getInt(1);
    }
  }

  static Timestamp toSqlTimestamp(DateTime dateTime)
  {
    if (dateTime == null)
    {
      return null;
    }

    Instant instant = OffsetDateTime.of(
        dateTime.getYear(), dateTime.getMonth(), dateTime.getDay(),
        dateTime.getHours(), dateTime.getMinutes(), dateTime.getSeconds(), dateTime.getNanos(),
        ZoneOffset.ofTotalSeconds((int) dateTime.getUtcOffset().getSeconds())).toInstant();

    return Timestamp.from(instant);
  }

  static DateTime toDateTime(Timestamp timestamp)
  {
    if (timestamp == null)
    {
      return null;
    }

    OffsetDateTime dateTime = OffsetDateTime.ofInstant(timestamp.toInstant(), ZoneOffset.UTC);

    return DateTime.newBuilder()
        .setYear(dateTime.getYear())
        .setMonth(dateTime.getMonthValue())
        .setDay(dateTime.getDayOfMonth())
        .setHours(dateTime.getHour())
        .setMinutes(dateTime.getMinute())
        .setSeconds(dateTime.getSecond())
        .setNanos(dateTime.getNano())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }
}