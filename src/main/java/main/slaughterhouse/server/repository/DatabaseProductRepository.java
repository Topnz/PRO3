package main.slaughterhouse.server.repository;

import main.slaughterhouse.dao.ProductDAO;
import main.slaughterhouse.domain.Product;
import main.slaughterhouse.domain.TrayUsage;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * {@link ProductRepository} on top of the {@link ProductDAO}.
 * Products are created using a specified quantity of parts from each tray.
 * Database errors are thrown as {@link RepositoryException}.
 */
@Repository
public class DatabaseProductRepository implements ProductRepository
{
  private final ProductDAO productDAO;

  public DatabaseProductRepository(ProductDAO productDAO)
  {
    this.productDAO = productDAO;
  }

  //Create

  @Override
  public Product createProduct(Product product, List<TrayUsage> trays)
  {
    try
    {
      int productId = productDAO.create(product, trays);
      return productDAO.getById(productId).orElseThrow();
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not create product " + product.getProductId(), e);
    }
  }

  //Read

  @Override
  public Optional<Product> findProductById(int id)
  {
    try
    {
      return productDAO.getById(id);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not read product " + id, e);
    }
  }

  @Override
  public int countUsedPartsByTrayId(int trayId)
  {
    try
    {
      return productDAO.countUsedPartsByTrayId(trayId);
    }
    catch (SQLException e)
    {
      throw new RepositoryException("Could not count used parts on tray " + trayId, e);
    }
  }
}