package main.slaughterhouse.domain;

import com.google.type.DateTime;

import java.util.Objects;

public class Animal
{
  private int animalId;
  private DateTime arrivalTime;
  private AnimalType species;
  private DateTime registrationTime;
  private float weight;
  private String origin;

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
    Animal animal = (Animal) o;
    return animalId == animal.animalId
        && Float.compare(weight, animal.weight) == 0 && Objects.equals(
        arrivalTime, animal.arrivalTime) && species == animal.species
        && Objects.equals(registrationTime, animal.registrationTime)
        && Objects.equals(origin, animal.origin);
  }

  @Override public int hashCode()
  {
    return Objects.hash(animalId, arrivalTime, species, registrationTime,
        weight, origin);
  }
}
