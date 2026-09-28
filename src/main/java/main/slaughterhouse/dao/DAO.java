package main.slaughterhouse.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface DAO<T>
{
  void create(T item) throws SQLException;

  void update(T item) throws SQLException;

  void delete(int id) throws SQLException;

  Optional<T> getById(int id) throws SQLException;

  List<T> getAll() throws SQLException;
}