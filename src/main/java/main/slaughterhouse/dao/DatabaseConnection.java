package main.slaughterhouse.dao;

import com.google.protobuf.Duration;
import com.google.type.DateTime;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Properties;

/**
 * Opens JDBC connections to the Neon (PostgreSQL) database.
 * <p>
 * Settings are read from the file db.properties in the project folder
 * same names override the file:
 * <ul>
 *   <li>NEON_DB_URL, e.g. jdbc:postgresql://ep-xxx.eu-central-1.aws.neon.tech/neondb?sslmode=require</li>
 *   <li>NEON_DB_USER</li>
 *   <li>NEON_DB_PASSWORD</li>
 * </ul>
 */
public class DatabaseConnection
{
  public static final Path CONFIG_FILE = Path.of("db.properties");

  private final String url;
  private final String user;
  private final String password;

  public DatabaseConnection(String url, String user, String password)
  {
    this.url = url;
    this.user = user;
    this.password = password;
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

  public Connection getConnection() throws SQLException
  {
    return DriverManager.getConnection(url, user, password);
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