package main.slaughterhouse.server.assembler.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import main.slaughterhouse.domain.PartType;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.util.List;
import java.util.Objects;

/**
 * A tray as JSON, with HATEOAS links. The parts themselves are behind the
 * "parts" link; partIds lists which parts lie on the tray.
 */
@Relation(collectionRelation = "trays", itemRelation = "tray")
public class TrayModel extends RepresentationModel<TrayModel>
{
  private final int trayId;
  private final PartType partType;
  private final float maxWeight;
  private final float currentWeight;
  private final List<Integer> partIds;

  @JsonCreator
  public TrayModel(@JsonProperty("trayId") int trayId,
      @JsonProperty("partType") PartType partType,
      @JsonProperty("maxWeight") float maxWeight,
      @JsonProperty("currentWeight") float currentWeight,
      @JsonProperty("partIds") List<Integer> partIds)
  {
    this.trayId = trayId;
    this.partType = partType;
    this.maxWeight = maxWeight;
    this.currentWeight = currentWeight;
    this.partIds = List.copyOf(partIds);
  }

  public int getTrayId()
  {
    return trayId;
  }

  public PartType getPartType()
  {
    return partType;
  }

  public float getMaxWeight()
  {
    return maxWeight;
  }

  public float getCurrentWeight()
  {
    return currentWeight;
  }

  public List<Integer> getPartIds()
  {
    return partIds;
  }

  // Compares data and links (super.equals), so two models are only equal
  // if they also point to the same places.
  @Override public boolean equals(Object o)
  {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass() || !super.equals(o))
      return false;
    TrayModel other = (TrayModel) o;
    return trayId == other.trayId
        && Float.compare(maxWeight, other.maxWeight) == 0
        && Float.compare(currentWeight, other.currentWeight) == 0
        && partType == other.partType
        && partIds.equals(other.partIds);
  }

  @Override public int hashCode()
  {
    return Objects.hash(super.hashCode(), trayId, partType, maxWeight, currentWeight, partIds);
  }
}
