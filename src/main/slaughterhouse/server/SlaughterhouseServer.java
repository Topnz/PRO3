package main.slaughterhouse.server;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import main.slaughterhouse.domain.*;

import java.io.IOException;

public class SlaughterhouseServer
{
  public static void main(String[] args)
      throws InterruptedException, IOException
  {
    DomainList<Animal> animalList = new AnimalList();
    PartList partList = new PartList();
    TrayList trayList = new TrayList();
    DomainList<Product> productList = new ProductList();

    Server server = ServerBuilder
        .forPort(9090)
        .addService(new SlaughterhouseImpl(animalList, partList, trayList, productList))
        .build();

    server.start();
    server.awaitTermination();
  }
}
