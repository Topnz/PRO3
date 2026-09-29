package main.slaughterhouse.client;

import io.grpc.Channel;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import slaughterhouse.SlaughterhouseServiceGrpc;

public class SlaughterhouseClient
{
  private final ManagedChannel channel;
  private final SlaughterhouseServiceGrpc.SlaughterhouseServiceBlockingStub stub;

  public SlaughterhouseClient()
  {
    Channel = ManagedChannelBuilder
        .forAddress("localhost", 9090)
        .usePlaintext()
        .build();

    stub = SlaughterhouseServiceGrpc.newBlockingStub(channel);
  }

}
