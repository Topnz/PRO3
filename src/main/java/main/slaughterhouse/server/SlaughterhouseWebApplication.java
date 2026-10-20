package main.slaughterhouse.server;

import main.slaughterhouse.dao.AnimalDAO;
import main.slaughterhouse.dao.AnimalDAOImpl;
import main.slaughterhouse.dao.DatabaseConnection;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Starts the web API on https://localhost:8443 (see application.properties).
 * <p>
 * Runs next to the gRPC server (SlaughterhouseServer) and uses the same DAOs,
 * so both see the same data. Run it from the project folder so db.properties,
 * ssl.properties and slaughterhouse.p12 are found.
 */
@SpringBootApplication
public class SlaughterhouseWebApplication
{
  public static void main(String[] args)
  {
    SpringApplication.run(SlaughterhouseWebApplication.class, args);
  }

  @Bean
  public DatabaseConnection databaseConnection()
  {
    return DatabaseConnection.fromConfig();
  }

  @Bean
  public AnimalDAO animalDAO(DatabaseConnection database)
  {
    return new AnimalDAOImpl(database);
  }
}
