package main.slaughterhouse.domain;

public class RepackProduct extends Product
{
  private PartType partType;
  private int quantity;

  public RepackProduct(int productId, PartType partType, int quantity)
  {
    super(productId);
    this.partType = partType;
    this.quantity = quantity;
  }

  public PartType getPartType()
  {
    return partType;
  }

  public void setPartType(PartType partType)
  {
    this.partType = partType;
  }

  public int getQuantity()
  {
    return quantity;
  }

  public void setQuantity(int quantity)
  {
    this.quantity = quantity;
  }

  @Override
  public ProductCategory getProductCategory()
  {
    return ProductCategory.REPACK_PRODUCT;
  }
}
