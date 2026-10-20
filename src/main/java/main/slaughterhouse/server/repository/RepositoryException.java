package main.slaughterhouse.server.repository;

/**
 * Thrown when the database fails, so callers of a repository do not have to
 * handle SQLException. The original SQLException is kept as the cause.
 */
public class RepositoryException extends RuntimeException
{
  public RepositoryException(String message, Throwable cause)
  {
    super(message, cause);
  }
}
