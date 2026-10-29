package main.slaughterhouse.server.service;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.domain.*;
import main.slaughterhouse.server.repository.PartRepository;
import main.slaughterhouse.server.repository.ProductRepository;
import main.slaughterhouse.server.repository.TrayRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

/**
 * Station 3: creates products using parts from registered trays.
 *
 * Checks that the trays exist, contain the correct part types,
 * and have enough unused parts.
 *
 * Invalid input gives an IllegalArgumentException (HTTP 400),
 * an unknown id a NoSuchElementException (404) and a broken
 * business rule a {@link BusinessRuleException} (409).
 */
@Service
public class ProductService implements ProductServiceInterface
{
  private final ProductRepository productRepository;
  private final TrayRepository trayRepository;
  private final PartRepository partRepository;

  public ProductService(ProductRepository productRepository,
      TrayRepository trayRepository,
      PartRepository partRepository)
  {
    this.productRepository = productRepository;
    this.trayRepository = trayRepository;
    this.partRepository = partRepository;
  }

  //Create

  @Override
  public Product createProduct(ProductCategory productCategory,
      String destination,
      List<TrayUsage> trays,
      AnimalType animalType,
      PartType partType,
      Integer quantity)
  {
    // Validate input
    if (productCategory == null)
    {
      throw new IllegalArgumentException("productCategory is required");
    }
    if (destination == null || destination.isBlank())
    {
      throw new IllegalArgumentException("destination is required");
    }
    if (trays == null || trays.isEmpty())
    {
      throw new IllegalArgumentException("At least one tray is required");
    }

    Set<Integer> usedTrayIds = new HashSet<>();

    for (TrayUsage usage : trays)
    {
      if (usage == null || usage.trayId() <= 0 || usage.quantity() <= 0)
      {
        throw new IllegalArgumentException("Each tray must have a positive id and quantity");
      }
      if (!usedTrayIds.add(usage.trayId()))
      {
        throw new IllegalArgumentException("Tray " + usage.trayId() + " is listed more than once");
      }
    }

    // Create the correct product type
    Product product;

    if (productCategory == ProductCategory.REPACK_PRODUCT)
    {
      if (partType == null || quantity == null || quantity <= 0)
      {
        throw new IllegalArgumentException("partType and positive quantity are required");
      }

      int totalQuantity = trays.stream()
          .mapToInt(TrayUsage::quantity)
          .sum();

      if (totalQuantity != quantity)
      {
        throw new BusinessRuleException(
            "Total tray quantity must equal product quantity " + quantity);
      }

      product = new RepackProduct(0, partType, quantity);
    }
    else if (productCategory == ProductCategory.HALF_ANIMAL_PRODUCT)
    {
      if (animalType == null)
      {
        throw new IllegalArgumentException("animalType is required");
      }

      product = new HalfAnimalProduct(0, animalType);
    }
    else
    {
      throw new IllegalArgumentException("Unknown product category");
    }

    // Check trays and available parts
    Set<PartType> suppliedPartTypes = new HashSet<>();

    for (TrayUsage usage : trays)
    {
      Tray tray = trayRepository.findTrayById(usage.trayId())
          .orElseThrow(() -> new NoSuchElementException(
              "No tray with id " + usage.trayId()));

      suppliedPartTypes.add(tray.getPartType());

      if (product instanceof RepackProduct repack
          && tray.getPartType() != repack.getPartType())
      {
        throw new BusinessRuleException(
            "Tray " + usage.trayId() + " is for "
                + tray.getPartType() + ", not " + repack.getPartType());
      }

      if (product instanceof HalfAnimalProduct half
          && !half.getRequiredPartTypes().contains(tray.getPartType()))
      {
        throw new BusinessRuleException(
            "Tray " + usage.trayId() + " has an invalid part type for "
                + half.getAnimalType());
      }

      int registeredParts = partRepository.findByTrayId(usage.trayId()).size();
      int alreadyUsed = productRepository.countUsedPartsByTrayId(usage.trayId());
      int availableParts = registeredParts - alreadyUsed;

      if (usage.quantity() > availableParts)
      {
        throw new BusinessRuleException(
            "Tray " + usage.trayId() + " only has "
                + availableParts + " available parts");
      }
    }

    // Check required part types for half animal products
    if (product instanceof HalfAnimalProduct half)
    {
      if (!suppliedPartTypes.containsAll(half.getRequiredPartTypes()))
      {
        throw new BusinessRuleException(
            "Not all required part types are included for "
                + half.getAnimalType());
      }
    }

    // Set product information
    product.setDestination(destination);
    product.setPackedTime(now());

    for (TrayUsage usage : trays)
    {
      product.setTrayId(usage.trayId());
    }

    return productRepository.createProduct(product, trays);
  }

  //Read

  @Override
  public Optional<Product> findProductById(int id)
  {
    return productRepository.findProductById(id);
  }

  //Helpers

  private static DateTime now()
  {
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

    return DateTime.newBuilder()
        .setYear(now.getYear())
        .setMonth(now.getMonthValue())
        .setDay(now.getDayOfMonth())
        .setHours(now.getHour())
        .setMinutes(now.getMinute())
        .setSeconds(now.getSecond())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }
}