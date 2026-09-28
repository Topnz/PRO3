package main.slaughterhouse.domain;

import java.util.Collection;
import java.util.Optional;

public interface DomainList<T>
{
  void add(T item);

  void remove(int id);

  Optional<T> getById(int id);

  Collection<T> getAll();

  int size();
}
