package main.slaughterhouse.client;

import main.slaughterhouse.domain.Animal;
import main.dto.DTOFactory;

import java.util.ArrayList;
import java.util.List;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import slaughterhouse.ProductRequest;
import slaughterhouse.RecallAnimalResponse;
import slaughterhouse.Slaughterhouse;
import slaughterhouse.SlaughterhouseServiceGrpc;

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
    // Vi tester client-metoderne her senere
    managedChannel.shutdown();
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
    catch (Exception ex)
    {
      ex.printStackTrace();
      return new ArrayList<>();
    }
  }

}
