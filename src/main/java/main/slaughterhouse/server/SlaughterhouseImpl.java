package main.slaughterhouse.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import main.dto.DTOFactory;
import main.slaughterhouse.dao.AnimalDAO;
import main.slaughterhouse.dao.ProductDAO;
import main.slaughterhouse.domain.*;
import slaughterhouse.*;

import java.sql.SQLException;
import java.util.*;

public class SlaughterhouseImpl
    extends SlaughterhouseServiceGrpc.SlaughterhouseServiceImplBase
{
  private final AnimalDAO animalDAO;
  private final ProductDAO productDAO;

  public SlaughterhouseImpl(AnimalDAO animalDAO, ProductDAO productDAO)
  {
    this.animalDAO = animalDAO;
    this.productDAO = productDAO;
  }

  @Override
  public void getAnimal(AnimalRequest request,
      StreamObserver<AnimalResponse> responseObserver)
  {
    try
    {
      Animal animal = requireFound(animalDAO.getById(request.getAnimalId()),
          "No animal with id " + request.getAnimalId(), responseObserver);
      if (animal == null) return;

      responseObserver.onNext(DTOFactory.createAnimalResponse(animal));
      responseObserver.onCompleted();
    }
    catch (SQLException e)
    {
      sendDatabaseError(e, responseObserver);
    }
  }

  @Override
  public void getProduct(ProductRequest request,
      StreamObserver<ProductResponse> responseObserver)
  {
    try
    {
      Product product = requireFound(productDAO.getById(request.getProductId()),
          "No product with id " + request.getProductId(), responseObserver);
      if (product == null) return;

      responseObserver.onNext(DTOFactory.createProductResponse(product));
      responseObserver.onCompleted();
    }
    catch (SQLException e)
    {
      sendDatabaseError(e, responseObserver);
    }
  }

  @Override
  public void recallAnimal(ProductRequest request,
      StreamObserver<RecallAnimalResponse> responseObserver)
  {
    try
    {
      Product product = requireFound(productDAO.getById(request.getProductId()),
          "No product with id " + request.getProductId(), responseObserver);
      if (product == null) return;

      List<Animal> animals = animalDAO.getAnimalsByProductId(product.getProductId());

      responseObserver.onNext(DTOFactory.createRecallAnimalResponse(animals));
      responseObserver.onCompleted();
    }
    catch (SQLException e)
    {
      sendDatabaseError(e, responseObserver);
    }
  }

  @Override
  public void reportProduct(AnimalRequest request,
      StreamObserver<RecallProductsResponse> responseObserver)
  {
    try
    {
      Animal animal = requireFound(animalDAO.getById(request.getAnimalId()),
          "No animal with id " + request.getAnimalId(), responseObserver);
      if (animal == null) return;

      List<Product> products = productDAO.getProductsByAnimalId(animal.getAnimalId());

      responseObserver.onNext(DTOFactory.createRecallProductsResponse(products));
      responseObserver.onCompleted();
    }
    catch (SQLException e)
    {
      sendDatabaseError(e, responseObserver);
    }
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

  private void sendDatabaseError(SQLException e, StreamObserver<?> responseObserver)
  {
    responseObserver.onError(Status.INTERNAL
        .withDescription("Database error: " + e.getMessage())
        .withCause(e)
        .asRuntimeException());
  }
}