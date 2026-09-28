package main.slaughterhouse.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class AnimalList implements DomainList<Animal>
{
  private final Map<Integer, Animal> animals;

  public AnimalList()
  {
    animals = new HashMap<>();
  }

  @Override
  public void add(Animal animal)
  {
    animals.put(animal.getAnimalId(), animal);
  }

  @Override
  public void remove(int animalId)
  {
    animals.remove(animalId);
  }

  @Override
  public Optional<Animal> getById(int animalId)
  {
    return Optional.ofNullable(animals.get(animalId));
  }

  @Override
  public Collection<Animal> getAll()
  {
    return Collections.unmodifiableCollection(animals.values());
  }

  @Override
  public int size()
  {
    return animals.size();
  }
}
