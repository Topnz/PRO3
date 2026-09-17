package main.slaughterhouse.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import main.dto.DTOFactory;
import main.slaughterhouse.domain.*;
import slaughterhouse.*;

import java.util.*;

public class SlaughterhouseImpl
    extends SlaughterhouseServiceGrpc.SlaughterhouseServiceImplBase
{
  private final DomainList<Animal> animalList;
  private final PartList partList;
  private final TrayList trayList;
  private final DomainList<Product> productList;

  public SlaughterhouseImpl(DomainList<Animal> animalList, PartList partList,
      TrayList trayList, DomainList<Product> productList)
  {
    this.animalList = animalList;
    this.partList = partList;
    this.trayList = trayList;
    this.productList = productList;
  }

  @Override
  public void getAnimal(AnimalRequest request,
      StreamObserver<AnimalResponse> responseObserver)
  {
    Animal animal = requireFound(animalList.getById(request.getAnimalId()),
        "No animal with id " + request.getAnimalId(), responseObserver);
    if (animal == null) return;

    responseObserver.onNext(DTOFactory.createAnimalResponse(animal));
    responseObserver.onCompleted();
  }

  @Override
  public void getProduct(ProductRequest request,
      StreamObserver<ProductResponse> responseObserver)
  {
    Product product = requireFound(productList.getById(request.getProductId()),
        "No product with id " + request.getProductId(), responseObserver);
    if (product == null) return;

    responseObserver.onNext(DTOFactory.createProductResponse(product));
    responseObserver.onCompleted();
  }

  @Override
  public void recallAnimal(ProductRequest request,
      StreamObserver<RecallAnimalResponse> responseObserver)
  {
    Product product = requireFound(productList.getById(request.getProductId()),
        "No product with id " + request.getProductId(), responseObserver);
    if (product == null) return;

    Collection<Tray> trays = trayList.getAllWithIds(product.getTrayIds());

    Set<Animal> animals = new LinkedHashSet<>();

    for (Tray tray : trays)
    {
      for (Part part : tray.getParts())
      {
        Animal animal = requireFound(animalList.getById(part.getAnimalId()),
            "No animal with id " + part.getAnimalId(), responseObserver);
        if (animal == null) return;

        animals.add(animal);
      }
    }

    responseObserver.onNext(DTOFactory.createRecallAnimalResponse(animals));
    responseObserver.onCompleted();
  }

  @Override
  public void reportProduct(AnimalRequest request,
      StreamObserver<RecallProductsResponse> responseObserver)
  {
    Animal animal = requireFound(animalList.getById(request.getAnimalId()),
        "No animal with id " + request.getAnimalId(), responseObserver);
    if (animal == null) return;

    List<Part> parts = partList.getPartsByAnimalId(animal.getAnimalId());

    Set<Integer> trayIds = new LinkedHashSet<>();

    for (Tray tray : trayList.getAll())
    {
      for (Part part : tray.getParts())
      {
        if (parts.contains(part))
        {
          trayIds.add(tray.getTrayId());
          break;
        }
      }
    }

    Set<Product> products = new LinkedHashSet<>();

    for (Product product : productList.getAll())
    {
      if (!Collections.disjoint(product.getTrayIds(), trayIds))
      {
        products.add(product);
      }
    }

    responseObserver.onNext(DTOFactory.createRecallProductsResponse(products));
    responseObserver.onCompleted();
  }

  private <T> T requireFound(Optional<T> optional, String notFoundMessage,
      StreamObserver<?> responseObserver)
  {
    if (optional.isPresent())
    {
      return optional.get();
    }

    responseObserver.onError(Status.NOT_FOUND
        .withDescription(notFoundMessage)
        .asRuntimeException());

    return null;
  }
}