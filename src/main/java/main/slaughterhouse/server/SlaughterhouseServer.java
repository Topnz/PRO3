package main.slaughterhouse.server;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import main.slaughterhouse.dao.*;

import java.io.IOException;

public class SlaughterhouseServer
{
  public static void main(String[] args)
      throws InterruptedException, IOException
  {
    DatabaseConnection database = DatabaseConnection.fromConfig();

    AnimalDAO animalDAO = new AnimalDAOImpl(database);
    ProductDAO productDAO = new ProductDAOImpl(database);

    Server server = ServerBuilder
        .forPort(9090)
        .addService(new SlaughterhouseImpl(animalDAO, productDAO))
        .build();

    server.start();
    server.awaitTermination();
  }
}