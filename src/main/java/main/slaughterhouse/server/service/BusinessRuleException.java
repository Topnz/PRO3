package main.slaughterhouse.server.service;

/**
 * Thrown when a request is valid on its own but breaks a rule about the
 * existing data - e.g. a part that would make its tray too heavy. The web API
 * answers 409 Conflict.
 */
public class BusinessRuleException extends RuntimeException
{
  public BusinessRuleException(String message)
  {
    super(message);
  }
}
