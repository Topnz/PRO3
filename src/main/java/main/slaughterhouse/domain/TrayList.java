package main.slaughterhouse.domain;

import java.util.*;
import java.util.stream.Collectors;

public class TrayList implements DomainList<Tray>
{
  private final Map<Integer, Tray> trays;

  public TrayList()
  {
    trays = new HashMap<>();
  }

  @Override
  public void add(Tray tray)
  {
    trays.put(tray.getTrayId(), tray);
  }

  @Override
  public void remove(int trayId)
  {
    trays.remove(trayId);
  }

  @Override
  public Optional<Tray> getById(int trayId)
  {
    return Optional.ofNullable(trays.get(trayId));
  }

  public Collection<Tray> getAllWithIds(List<Integer> ids)
  {
    return trays.values().stream()
        .filter(tray -> ids.contains(tray.getTrayId()))
        .collect(Collectors.toUnmodifiableList());
  }

  @Override
  public Collection<Tray> getAll()
  {
    return Collections.unmodifiableCollection(trays.values());
  }

  @Override
  public int size()
  {
    return trays.size();
  }

  public List<Tray> getTraysByPartType(PartType partType)
  {
    return trays.values().stream()
        .filter(tray -> tray.getPartType() == partType)
        .collect(Collectors.toUnmodifiableList());
  }
}
