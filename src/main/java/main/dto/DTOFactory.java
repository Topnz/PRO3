package main.dto;

import com.google.protobuf.Duration;
import com.google.protobuf.Timestamp;
import com.google.type.DateTime;

import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.Product;

import slaughterhouse.AnimalRequest;
import slaughterhouse.AnimalResponse;
import slaughterhouse.ProductRequest;
import slaughterhouse.ProductResponse;
import slaughterhouse.ProductType;
import slaughterhouse.RecallAnimalResponse;
import slaughterhouse.RecallProductsRequest;
import slaughterhouse.RecallProductsResponse;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class DTOFactory
{
  public static AnimalRequest createAnimalRequest(int animalId)
  {
    return AnimalRequest.newBuilder()
        .setAnimalId(animalId)
        .build();
  }

  public static AnimalResponse createAnimalResponse(Animal animal)
  {
    return AnimalResponse.newBuilder()
        .setAnimalId(animal.getAnimalId())
        .setArrivalTime(toTimestamp(animal.getArrivalTime()))
        .setRegistrationTime(toTimestamp(animal.getRegistrationTime()))
        .setSpecies(toProtoAnimalType(animal.getSpecies()))
        .setWeight(animal.getWeight())
        // Proto strings cannot be null - an unknown origin is sent as "".
        .setOrigin(animal.getOrigin() == null ? "" : animal.getOrigin())
        .build();
  }

  public static RecallAnimalResponse createRecallAnimalResponse(Collection<Animal> animals)
  {
    RecallAnimalResponse.Builder builder = RecallAnimalResponse.newBuilder();

    for (Animal animal : animals)
    {
      builder.addAnimals(createAnimalResponse(animal));
    }

    return builder.build();
  }

  public static ProductRequest createProductRequest(int productId)
  {
    return ProductRequest.newBuilder()
        .setProductId(productId)
        .build();
  }

  public static ProductResponse createProductResponse(Product product)
  {
    // Proto fields cannot be null - unknown values are left unset or sent as "".
    ProductResponse.Builder builder = ProductResponse.newBuilder()
        .setProductId(product.getProductId())
        .setProductType(toProtoProductType(product))
        .setDestination(product.getDestination() == null ? "" : product.getDestination())
        .addAllTrayIds(product.getTrayIds())
        .setRecalled(product.isRecalled())
        .setRecallReason(product.getRecallReason() == null ? "" : product.getRecallReason());

    if (product.getPackedTime() != null)
    {
      builder.setPackedTime(toTimestamp(product.getPackedTime()));
    }
    if (product.isRecalled())
    {
      builder.setRecalledTime(toTimestamp(product.getRecalledAt()));
    }
    return builder.build();
  }

  public static RecallProductsRequest createRecallProductsRequest(int animalId, String reason)
  {
    return RecallProductsRequest.newBuilder()
        .setAnimalId(animalId)
        .setReason(reason == null ? "" : reason)
        .build();
  }

  public static RecallProductsResponse createRecallProductsResponse(Collection<Product> products)
  {
    RecallProductsResponse.Builder builder = RecallProductsResponse.newBuilder();

    for (Product product : products)
    {
      builder.addProducts(createProductResponse(product));
    }

    return builder.build();
  }

  public static Animal createAnimal(AnimalResponse response)
  {
    Animal animal = new Animal();
    animal.setArrivalTime(toDateTime(response.getArrivalTime()));
    animal.setAnimalId(response.getAnimalId());
    animal.setSpecies(toDomainAnimalType(response.getSpecies()));
    animal.setRegistrationTime(toDateTime(response.getRegistrationTime()));
    animal.setWeight(response.getWeight());
    animal.setOrigin(response.getOrigin().isEmpty() ? null : response.getOrigin());

    return animal;
  }

  public static List<Animal> createAnimals(RecallAnimalResponse response)
  {
    List<Animal> animals = new ArrayList<>();

    for (AnimalResponse animalResponse : response.getAnimalsList())
    {
      animals.add(createAnimal(animalResponse));
    }

    return animals;
  }

  private static slaughterhouse.AnimalType toProtoAnimalType(
      main.slaughterhouse.domain.AnimalType species)
  {
    switch (species)
    {
      case COW:
        return slaughterhouse.AnimalType.COW;
      case PIG:
        return slaughterhouse.AnimalType.PIG;
      case CHICKEN:
        return slaughterhouse.AnimalType.CHICKEN;
      case LAMB:
        return slaughterhouse.AnimalType.LAMB;
      default:
        throw new IllegalArgumentException("Unknown animal type: " + species);
    }
  }

  private static main.slaughterhouse.domain.AnimalType toDomainAnimalType(
      slaughterhouse.AnimalType species)
  {
    switch (species)
    {
      case COW:
        return main.slaughterhouse.domain.AnimalType.COW;
      case PIG:
        return main.slaughterhouse.domain.AnimalType.PIG;
      case CHICKEN:
        return main.slaughterhouse.domain.AnimalType.CHICKEN;
      case LAMB:
        return main.slaughterhouse.domain.AnimalType.LAMB;
      default:
        throw new IllegalArgumentException("Unknown animal type: " + species);
    }
  }

  private static ProductType toProtoProductType(Product product)
  {
    switch (product.getProductCategory())
    {
      case HALF_ANIMAL_PRODUCT:
        return ProductType.HALF_ANIMAL_PRODUCT;
      case REPACK_PRODUCT:
        return ProductType.REPACK_PRODUCT;
      default:
        throw new IllegalArgumentException(
            "Unknown product category: " + product.getProductCategory());
    }
  }

  private static Timestamp toTimestamp(DateTime dateTime)
  {
    Instant instant = OffsetDateTime.of(
        dateTime.getYear(), dateTime.getMonth(), dateTime.getDay(),
        dateTime.getHours(), dateTime.getMinutes(), dateTime.getSeconds(), dateTime.getNanos(),
        ZoneOffset.UTC).toInstant();

    return Timestamp.newBuilder()
        .setSeconds(instant.getEpochSecond())
        .setNanos(instant.getNano())
        .build();
  }

  private static DateTime toDateTime(Timestamp timestamp)
  {
    OffsetDateTime dateTime = OffsetDateTime.ofInstant(
        Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos()), ZoneOffset.UTC);

    return DateTime.newBuilder()
        .setYear(dateTime.getYear())
        .setMonth(dateTime.getMonthValue())
        .setDay(dateTime.getDayOfMonth())
        .setHours(dateTime.getHour())
        .setMinutes(dateTime.getMinute())
        .setSeconds(dateTime.getSecond())
        .setNanos(dateTime.getNano())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }
}
