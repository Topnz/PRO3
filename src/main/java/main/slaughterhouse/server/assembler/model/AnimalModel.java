package main.slaughterhouse.server.assembler.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import main.slaughterhouse.domain.AnimalType;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * An animal as JSON, with HATEOAS links. Times are LocalDateTime in UTC
 * (Jackson cannot handle protobuf DateTime). species, registrationTime and
 * weight are null for an animal that has arrived but is not registered yet.
 */
@Relation(collectionRelation = "animals", itemRelation = "animal")
public class AnimalModel extends RepresentationModel<AnimalModel>
  {
    private int animalId;
    private LocalDateTime arrivalTime;
    private AnimalType species;
    private LocalDateTime registrationTime;
    private Float weight;
    private String origin;

    @JsonCreator
    public AnimalModel(@JsonProperty("animalId") int animalId,
        @JsonProperty("arrivalTime") LocalDateTime arrivalTime,
        @JsonProperty("species") AnimalType species,
        @JsonProperty("registrationTime") LocalDateTime registrationTime,
        @JsonProperty("weight") Float weight,
        @JsonProperty("origin") String origin)
    {
      this.animalId = animalId;
      this.arrivalTime = arrivalTime;
      this.species = species;
      this.registrationTime = registrationTime;
      this.weight = weight;
      this.origin = origin;
    }

    public void setWeight(Float weight)
    {
      this.weight = weight;
    }

    public void setOrigin(String origin)
    {
      this.origin = origin;
    }

    public String getOrigin()
    {
      return origin;
    }

    public void setAnimalId(int animalId)
    {
      this.animalId = animalId;
    }

    public void setSpecies(AnimalType species)
    {
      this.species = species;
    }

    public void setRegistrationTime(LocalDateTime registrationTime)
    {
      this.registrationTime = registrationTime;
    }

    public int getAnimalId()
    {
      return animalId;
    }

    public LocalDateTime getArrivalTime()
    {
      return arrivalTime;
    }

    public AnimalType getSpecies()
    {
      return species;
    }

    public LocalDateTime getRegistrationTime()
    {
      return registrationTime;
    }

    public Float getWeight()
    {
      return weight;
    }

    public void setArrivalTime(LocalDateTime arrivalTime)
    {
      this.arrivalTime = arrivalTime;
    }

    // Compares data and links (super.equals), so two models are only equal
    // if they also point to the same places.
    @Override public boolean equals(Object o)
    {
      if (this == o)
        return true;
      if (o == null || getClass() != o.getClass() || !super.equals(o))
        return false;
      AnimalModel other = (AnimalModel) o;
      return animalId == other.animalId
          && Objects.equals(weight, other.weight)
          && Objects.equals(arrivalTime, other.arrivalTime)
          && species == other.species
          && Objects.equals(registrationTime, other.registrationTime)
          && Objects.equals(origin, other.origin);
    }

    @Override public int hashCode()
    {
      return Objects.hash(super.hashCode(), animalId, arrivalTime, species, registrationTime,
          weight, origin);
    }
  }
