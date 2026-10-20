package main.slaughterhouse.server.assembler.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import org.springframework.hateoas.RepresentationModel;

import java.util.Objects;

public class AnimalModel extends RepresentationModel<AnimalModel>
  {
    private int animalId;
    private DateTime arrivalTime;
    private AnimalType species;
    private DateTime registrationTime;
    private float weight;
    private String origin;

    @JsonCreator
    public AnimalModel(@JsonProperty("animalId") int animalId,
        @JsonProperty("arrivalTime") DateTime arrivalTime,
        @JsonProperty("species") AnimalType species,
        @JsonProperty("registrationTime") DateTime registrationTime,
        @JsonProperty("weight") float weight,
        @JsonProperty("origin") String origin)
    {
      this.animalId = animalId;
      this.arrivalTime = arrivalTime;
      this.species = species;
      this.registrationTime = registrationTime;
      this.weight = weight;
      this.origin = origin;
    }

    public void setWeight(float weight)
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

    public void setRegistrationTime(DateTime registrationTime)
    {
      this.registrationTime = registrationTime;
    }

    public int getAnimalId()
    {
      return animalId;
    }

    public DateTime getArrivalTime()
    {
      return arrivalTime;
    }

    public AnimalType getSpecies()
    {
      return species;
    }

    public DateTime getRegistrationTime()
    {
      return registrationTime;
    }

    public float getWeight()
    {
      return weight;
    }

    public void setArrivalTime(DateTime arrivalTime)
    {
      this.arrivalTime = arrivalTime;
    }

    @Override public boolean equals(Object o)
    {
      if (o == null || getClass() != o.getClass())
        return false;
      main.slaughterhouse.domain.Animal animal = (main.slaughterhouse.domain.Animal) o;
      return animalId == animal.getAnimalId()
          && Float.compare(weight, animal.getWeight()) == 0 && Objects.equals(
          arrivalTime, animal.getArrivalTime()) && species == animal.getSpecies()
          && Objects.equals(registrationTime, animal.getRegistrationTime())
          && Objects.equals(origin, animal.getOrigin());
    }

    @Override public int hashCode()
    {
      return Objects.hash(animalId, arrivalTime, species, registrationTime,
          weight, origin);
    }
  }

