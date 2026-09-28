package main.slaughterhouse.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class ProductList implements DomainList<Product>
{
  private final Map<Integer, Product> products;

  public ProductList()
  {
    products = new HashMap<>();
  }

  @Override
  public void add(Product product)
  {
    products.put(product.getProductId(), product);
  }

  @Override
  public void remove(int productId)
  {
    products.remove(productId);
  }

  @Override
  public Optional<Product> getById(int productId)
  {
    return Optional.ofNullable(products.get(productId));
  }

  @Override
  public Collection<Product> getAll()
  {
    return Collections.unmodifiableCollection(products.values());
  }

  @Override
  public int size()
  {
    return products.size();
  }
}
