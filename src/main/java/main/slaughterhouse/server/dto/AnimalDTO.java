package main.slaughterhouse.server.dto;

import com.google.protobuf.Duration;
import com.google.type.DateTime;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.domain.AnimalType;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * An animal as JSON in the web API, with HATEOAS links.
 * <p>
 * Animal itself cannot be used as JSON: it has no empty constructor and its
 * times are protobuf DateTime. Times here are LocalDateTime in UTC, like the
 * times the DAOs return.
 * <p>
 * species, weight and registrationTime are null for an animal that has
 * arrived but is not registered yet.
 */
@Relation(collectionRelation = "animals", itemRelation = "animal")
public class AnimalDTO extends RepresentationModel<AnimalDTO>
{
  private int animalId;
  private LocalDateTime arrivalTime;
  private LocalDateTime registrationTime;
  private AnimalType species;
  private Float weight;
  private String origin;

  // Used by Jackson when reading JSON from a request.
  public AnimalDTO()
  {
  }

  public static AnimalDTO fromAnimal(Animal animal)
  {
    AnimalDTO dto = new AnimalDTO();
    dto.animalId = animal.getAnimalId();
    dto.arrivalTime = toLocalDateTime(animal.getArrivalTime());
    dto.registrationTime = toLocalDateTime(animal.getRegistrationTime());
    dto.species = animal.getSpecies();
    // Animal stores a missing weight as 0.
    dto.weight = animal.getSpecies() == null && animal.getWeight() == 0 ? null : animal.getWeight();
    dto.origin = animal.getOrigin();
    return dto;
  }

  /**
   * @throws IllegalArgumentException if arrivalTime is missing
   */
  public Animal toAnimal()
  {
    if (arrivalTime == null)
    {
      throw new IllegalArgumentException("arrivalTime is required");
    }

    Animal animal = new Animal(toDateTime(arrivalTime));
    animal.setAnimalId(animalId);
    animal.setRegistrationTime(toDateTime(registrationTime));
    animal.setSpecies(species);
    animal.setWeight(weight == null ? 0 : weight);
    animal.setOrigin(origin);
    return animal;
  }

  public int getAnimalId()
  {
    return animalId;
  }

  public void setAnimalId(int animalId)
  {
    this.animalId = animalId;
  }

  public LocalDateTime getArrivalTime()
  {
    return arrivalTime;
  }

  public void setArrivalTime(LocalDateTime arrivalTime)
  {
    this.arrivalTime = arrivalTime;
  }

  public LocalDateTime getRegistrationTime()
  {
    return registrationTime;
  }

  public void setRegistrationTime(LocalDateTime registrationTime)
  {
    this.registrationTime = registrationTime;
  }

  public AnimalType getSpecies()
  {
    return species;
  }

  public void setSpecies(AnimalType species)
  {
    this.species = species;
  }

  public Float getWeight()
  {
    return weight;
  }

  public void setWeight(Float weight)
  {
    this.weight = weight;
  }

  public String getOrigin()
  {
    return origin;
  }

  public void setOrigin(String origin)
  {
    this.origin = origin;
  }

  private static LocalDateTime toLocalDateTime(DateTime time)
  {
    if (time == null)
    {
      return null;
    }
    return LocalDateTime.of(time.getYear(), time.getMonth(), time.getDay(),
        time.getHours(), time.getMinutes(), time.getSeconds(), time.getNanos());
  }

  private static DateTime toDateTime(LocalDateTime time)
  {
    if (time == null)
    {
      return null;
    }
    return DateTime.newBuilder()
        .setYear(time.getYear())
        .setMonth(time.getMonthValue())
        .setDay(time.getDayOfMonth())
        .setHours(time.getHour())
        .setMinutes(time.getMinute())
        .setSeconds(time.getSecond())
        .setNanos(time.getNano())
        .setUtcOffset(Duration.newBuilder().setSeconds(0).build())
        .build();
  }
}
