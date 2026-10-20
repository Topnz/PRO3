package main.slaughterhouse.client;

import main.slaughterhouse.domain.Animal;
import main.dto.DTOFactory;

import java.util.ArrayList;
import java.util.List;

import com.google.type.DateTime;
import io.grpc.StatusRuntimeException;
import main.dto.DTOFactory;
import main.slaughterhouse.domain.Animal;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import main.slaughterhouse.domain.Product;
import slaughterhouse.*;


public class SlaughterhouseClient
{
  public static void main(String[] args)
  {
    new SlaughterhouseClient().run();
  }

  private ManagedChannel managedChannel = ManagedChannelBuilder
      .forAddress("localhost", 9090)
      .usePlaintext()
      .build();
  private SlaughterhouseServiceGrpc.SlaughterhouseServiceBlockingStub stub =
      SlaughterhouseServiceGrpc.newBlockingStub(managedChannel);

  public void run()
  {
    try
    {
      int productId = 180001;
      int animalId = 100001;


      System.out.println("Animals in product " + productId + ":");
      for (Animal a : recallAnimals(productId))
      {
        System.out.println("  Animal #" + a.getAnimalId() + " " + a.getSpecies()
            + " " + a.getWeight() + " kg from " + a.getOrigin() + ", arrived " + format(a.getArrivalTime())
            + ", registered " + format(a.getRegistrationTime()));
      }

      System.out.println();

      System.out.println("Products with animal #" + animalId + ":");
      for (ProductResponse p : reportProducts(animalId))
      {
        System.out.println("  Product #" + p.getProductId() + " " + p.getProductType()
            + " -> " + p.getDestination() + ", trays " + p.getTrayIdsList());
      }
    }
    finally
    {
      managedChannel.shutdown();
    }
  }

  private Animal getAnimal(int animalId)
  {
    try
    {
    AnimalRequest request =
        DTOFactory.createAnimalRequest(animalId);

    AnimalResponse response =
        stub.getAnimal(request);
    return DTOFactory.createAnimal(response);
  }
    catch (StatusRuntimeException ex)
  {
    System.err.println("getAnimal failed!: " + ex.getStatus());
    return null;
  }
  }

  private ProductResponse getProcuct(int productId)
  {
    try
    {
      ProductRequest request =
          DTOFactory.createProductRequest(productId);
      return stub.getProduct(request);

    }
    catch (StatusRuntimeException ex)
    {
      System.err.println("getProduct failed!: " + ex.getStatus());
      return null;
    }
  }

  private List<Animal> recallAnimals(int productId)
  {
    try
    {
      ProductRequest request =
          DTOFactory.createProductRequest(productId);

      RecallAnimalResponse response =
          stub.recallAnimal(request);

      return DTOFactory.createAnimals(response);
    }
    catch (StatusRuntimeException ex)
    {
      System.err.println("recallAnimal failed!: " + ex.getStatus());
      return new ArrayList<>();
    }
  }

  private List<ProductResponse> reportProducts(int animalId)
  {
    try
    {
      AnimalRequest request =
          DTOFactory.createAnimalRequest(animalId);

      RecallProductsResponse response =
          stub.reportProduct(request);

      return response.getProductsList();
    }
    catch (StatusRuntimeException ex)
    {
      System.err.println("reportProduct failed!: " + ex.getStatus());
      return new ArrayList<>();
    }
  }

  private static String format(DateTime dt)
  {
    return String.format("%04d-%02d-%02d %02d:%02d:%02d",
        dt.getYear(), dt.getMonth(), dt.getDay(),
        dt.getHours(), dt.getMinutes(), dt.getSeconds());
  }

}
