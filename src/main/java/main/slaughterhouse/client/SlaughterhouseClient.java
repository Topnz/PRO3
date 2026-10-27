package main.slaughterhouse.client;

import main.slaughterhouse.domain.Animal;
import main.dto.DTOFactory;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.google.protobuf.Empty;
import com.google.protobuf.Timestamp;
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
  /**
   * Without arguments: looks up a product's animals, an animal's products and
   * the recall history. With {@code recall <animalId> [reason]}: recalls every
   * product the animal went into.
   */
  public static void main(String[] args)
  {
    SlaughterhouseClient client = new SlaughterhouseClient();
    if (args.length >= 2 && args[0].equals("recall"))
    {
      String reason = args.length > 2 ? String.join(" ", List.of(args).subList(2, args.length)) : "";
      client.runRecall(Integer.parseInt(args[1]), reason);
    }
    else
    {
      client.run();
    }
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
      printProducts(reportProducts(animalId));

      System.out.println();

      System.out.println("Recall history:");
      printProducts(getRecalledProducts());
    }
    finally
    {
      managedChannel.shutdown();
    }
  }

  public void runRecall(int animalId, String reason)
  {
    try
    {
      System.out.println("Recalled products with animal #" + animalId + ":");
      printProducts(recallProducts(animalId, reason));
    }
    finally
    {
      managedChannel.shutdown();
    }
  }

  private static void printProducts(List<ProductResponse> products)
  {
    for (ProductResponse p : products)
    {
      String recall = p.getRecalled()
          ? "  RECALLED " + format(p.getRecalledTime())
              + (p.getRecallReason().isEmpty() ? "" : " (" + p.getRecallReason() + ")")
          : "";
      System.out.println("  Product #" + p.getProductId() + " " + p.getProductType()
          + " -> " + p.getDestination() + ", trays " + p.getTrayIdsList() + recall);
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

  private List<ProductResponse> recallProducts(int animalId, String reason)
  {
    try
    {
      return stub.recallProducts(DTOFactory.createRecallProductsRequest(animalId, reason))
          .getProductsList();
    }
    catch (StatusRuntimeException ex)
    {
      System.err.println("recallProducts failed!: " + ex.getStatus());
      return new ArrayList<>();
    }
  }

  private List<ProductResponse> getRecalledProducts()
  {
    try
    {
      return stub.getRecalledProducts(Empty.getDefaultInstance()).getProductsList();
    }
    catch (StatusRuntimeException ex)
    {
      System.err.println("getRecalledProducts failed!: " + ex.getStatus());
      return new ArrayList<>();
    }
  }

  private static String format(Timestamp timestamp)
  {
    return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC)
        .format(Instant.ofEpochSecond(timestamp.getSeconds()));
  }

  private static String format(DateTime dt)
  {
    return String.format("%04d-%02d-%02d %02d:%02d:%02d",
        dt.getYear(), dt.getMonth(), dt.getDay(),
        dt.getHours(), dt.getMinutes(), dt.getSeconds());
  }

}
