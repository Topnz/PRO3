package main.slaughterhouse.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface DAO<T>
{
  /**
   * Saves a new item. If the item's id is 0 the database generates one.
   *
   * @return the item's id - the generated one if the id was 0
   */
  int create(T item) throws SQLException;

  void update(T item) throws SQLException;

  void delete(int id) throws SQLException;

  Optional<T> getById(int id) throws SQLException;

  List<T> getAll() throws SQLException;
}