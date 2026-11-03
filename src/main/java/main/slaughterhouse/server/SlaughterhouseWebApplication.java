package main.slaughterhouse.server;

import main.slaughterhouse.dao.AnimalDAO;
import main.slaughterhouse.dao.AnimalDAOImpl;
import main.slaughterhouse.dao.DatabaseConnection;
import main.slaughterhouse.dao.PartDAOImpl;
import main.slaughterhouse.dao.TrayDAO;
import main.slaughterhouse.dao.ProductDAO;
import main.slaughterhouse.dao.ProductDAOImpl;
import main.slaughterhouse.dao.TrayDAOImpl;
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

  // PartDAOImpl, not PartDAO: TrayDAOImpl needs the implementation to read
  // a tray's parts on the same connection.
  @Bean
  public PartDAOImpl partDAO(DatabaseConnection database)
  {
    return new PartDAOImpl(database);
  }

  @Bean
  public TrayDAO trayDAO(DatabaseConnection database, PartDAOImpl partDAO)
  {
    return new TrayDAOImpl(database, partDAO);
  }

  @Bean
  public ProductDAO productDAO(DatabaseConnection database)
  {
    return new ProductDAOImpl(database);
  }
}
