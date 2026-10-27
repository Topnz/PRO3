package main.slaughterhouse.server.assembler.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import main.slaughterhouse.domain.PartType;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A part as JSON, with HATEOAS links. registrationTime is a LocalDateTime in
 * UTC, and trayId is null when the part is not on a tray.
 */
@Relation(collectionRelation = "parts", itemRelation = "part")
public class PartModel extends RepresentationModel<PartModel>
{
  private final int partId;
  private final int animalId;
  private final PartType partType;
  private final float weight;
  private final LocalDateTime registrationTime;
  private final Integer trayId;

  @JsonCreator
  public PartModel(@JsonProperty("partId") int partId,
      @JsonProperty("animalId") int animalId,
      @JsonProperty("partType") PartType partType,
      @JsonProperty("weight") float weight,
      @JsonProperty("registrationTime") LocalDateTime registrationTime,
      @JsonProperty("trayId") Integer trayId)
  {
    this.partId = partId;
    this.animalId = animalId;
    this.partType = partType;
    this.weight = weight;
    this.registrationTime = registrationTime;
    this.trayId = trayId;
  }

  public int getPartId()
  {
    return partId;
  }

  public int getAnimalId()
  {
    return animalId;
  }

  public PartType getPartType()
  {
    return partType;
  }

  public float getWeight()
  {
    return weight;
  }

  public LocalDateTime getRegistrationTime()
  {
    return registrationTime;
  }

  public Integer getTrayId()
  {
    return trayId;
  }

  // Compares data and links (super.equals), so two models are only equal
  // if they also point to the same places.
  @Override public boolean equals(Object o)
  {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass() || !super.equals(o))
      return false;
    PartModel other = (PartModel) o;
    return partId == other.partId
        && animalId == other.animalId
        && Float.compare(weight, other.weight) == 0
        && partType == other.partType
        && Objects.equals(registrationTime, other.registrationTime)
        && Objects.equals(trayId, other.trayId);
  }

  @Override public int hashCode()
  {
    return Objects.hash(super.hashCode(), partId, animalId, partType, weight, registrationTime,
        trayId);
  }
}
