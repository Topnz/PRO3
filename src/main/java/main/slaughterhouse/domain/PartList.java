package main.slaughterhouse.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class PartList implements DomainList<Part>
{
  private final Map<Integer, Part> parts;

  public PartList()
  {
    parts = new HashMap<>();
  }

  @Override
  public void add(Part part)
  {
    parts.put(part.getPartId(), part);
  }

  @Override
  public void remove(int partId)
  {
    parts.remove(partId);
  }

  @Override
  public Optional<Part> getById(int partId)
  {
    return Optional.ofNullable(parts.get(partId));
  }

  @Override
  public Collection<Part> getAll()
  {
    return Collections.unmodifiableCollection(parts.values());
  }

  @Override
  public int size()
  {
    return parts.size();
  }

  public List<Part> getPartsByAnimalId(int animalId)
  {
    return parts.values().stream()
        .filter(part -> part.getAnimalId() == animalId)
        .collect(Collectors.toUnmodifiableList());
  }
}
