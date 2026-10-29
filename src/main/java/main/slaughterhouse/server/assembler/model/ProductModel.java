package main.slaughterhouse.server.assembler.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.ProductCategory;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * A product as JSON, with HATEOAS links.
 * Times are LocalDateTime in UTC.
 * animalType is used for half-animal products.
 * partType and quantity are used for repack products.
 */
@Relation(collectionRelation = "products", itemRelation = "product")
public class ProductModel extends RepresentationModel<ProductModel>
{
  private final int productId;
  private final ProductCategory productCategory;
  private final LocalDateTime packedTime;
  private final String destination;
  private final List<Integer> trayIds;
  private final AnimalType animalType;
  private final PartType partType;
  private final Integer quantity;
  private final LocalDateTime recalledAt;
  private final String recallReason;

  @JsonCreator
  public ProductModel(@JsonProperty("productId") int productId,
      @JsonProperty("productCategory") ProductCategory productCategory,
      @JsonProperty("packedTime") LocalDateTime packedTime,
      @JsonProperty("destination") String destination,
      @JsonProperty("trayIds") List<Integer> trayIds,
      @JsonProperty("animalType") AnimalType animalType,
      @JsonProperty("partType") PartType partType,
      @JsonProperty("quantity") Integer quantity,
      @JsonProperty("recalledAt") LocalDateTime recalledAt,
      @JsonProperty("recallReason") String recallReason)
  {
    this.productId = productId;
    this.productCategory = productCategory;
    this.packedTime = packedTime;
    this.destination = destination;
    this.trayIds = List.copyOf(trayIds);
    this.animalType = animalType;
    this.partType = partType;
    this.quantity = quantity;
    this.recalledAt = recalledAt;
    this.recallReason = recallReason;
  }

  public int getProductId()
  {
    return productId;
  }

  public ProductCategory getProductCategory()
  {
    return productCategory;
  }

  public LocalDateTime getPackedTime()
  {
    return packedTime;
  }

  public String getDestination()
  {
    return destination;
  }

  public List<Integer> getTrayIds()
  {
    return trayIds;
  }

  public AnimalType getAnimalType()
  {
    return animalType;
  }

  public PartType getPartType()
  {
    return partType;
  }

  public Integer getQuantity()
  {
    return quantity;
  }

  public LocalDateTime getRecalledAt()
  {
    return recalledAt;
  }

  public String getRecallReason()
  {
    return recallReason;
  }

  // Compares data and links (super.equals), so two models are only equal
  // if they also point to the same places.
  @Override
  public boolean equals(Object o)
  {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass() || !super.equals(o))
      return false;

    ProductModel other = (ProductModel) o;

    return productId == other.productId
        && productCategory == other.productCategory
        && Objects.equals(packedTime, other.packedTime)
        && Objects.equals(destination, other.destination)
        && Objects.equals(trayIds, other.trayIds)
        && animalType == other.animalType
        && partType == other.partType
        && Objects.equals(quantity, other.quantity)
        && Objects.equals(recalledAt, other.recalledAt)
        && Objects.equals(recallReason, other.recallReason);
  }

  @Override
  public int hashCode()
  {
    return Objects.hash(super.hashCode(), productId, productCategory,
        packedTime, destination, trayIds, animalType, partType,
        quantity, recalledAt, recallReason);
  }
}