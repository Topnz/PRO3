package main.slaughterhouse.server.controller;

import main.slaughterhouse.server.repository.RepositoryException;
import main.slaughterhouse.server.service.BusinessRuleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.NoSuchElementException;

/**
 * Turns exceptions from the service and repository into HTTP answers with a
 * ProblemDetail body ({"status", "title", "detail", ...}).
 */
@RestControllerAdvice
public class ApiExceptionHandler
{
  // PostgreSQL error codes (SQLState).
  private static final String FOREIGN_KEY_VIOLATION = "23503";
  // Raised by the recall triggers: recalled products and their parts are locked.
  private static final String RESTRICT_VIOLATION = "23001";
  private static final String CHECK_VIOLATION = "23514";

  /** Invalid input - from the service, or an unknown country in the DAO. */
  @ExceptionHandler(IllegalArgumentException.class)
  public ProblemDetail badRequest(IllegalArgumentException e)
  {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  /** Unknown id on update/delete. */
  @ExceptionHandler(NoSuchElementException.class)
  public ProblemDetail notFound(NoSuchElementException e)
  {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  /** A broken business rule, e.g. a part that would make its tray too heavy. */
  @ExceptionHandler(BusinessRuleException.class)
  public ProblemDetail conflict(BusinessRuleException e)
  {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  /**
   * Database errors. A foreign key violation - e.g. deleting an animal that
   * has been cut into parts - is a conflict with other data (409), and so is
   * changing or deleting a recalled product or one of its parts (409). A CHECK
   * violation is invalid input the service did not catch (400). Anything else
   * is our fault (500), and the SQL details are not sent to the client.
   */
  @ExceptionHandler(RepositoryException.class)
  public ProblemDetail databaseError(RepositoryException e)
  {
    String sqlState = e.getCause() instanceof SQLException sqlException
        ? sqlException.getSQLState() : null;

    if (FOREIGN_KEY_VIOLATION.equals(sqlState))
    {
      return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
          e.getMessage() + ": other data still refers to it");
    }
    if (RESTRICT_VIOLATION.equals(sqlState))
    {
      return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
          e.getMessage() + ": it is part of a recalled product");
    }
    if (CHECK_VIOLATION.equals(sqlState))
    {
      return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
          e.getMessage() + ": a value is not allowed");
    }
    return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
  }
}
