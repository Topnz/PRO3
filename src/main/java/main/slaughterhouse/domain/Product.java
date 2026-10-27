package main.slaughterhouse.domain;

import com.google.type.DateTime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Product
{
  private final int productId;
  private DateTime packedTime;
  private String destination;
  private final ArrayList<Integer> trayIds;
  // Null until the product is recalled. A recalled product is kept, never deleted.
  private DateTime recalledAt;
  private String recallReason;

  protected Product(int productId)
  {
    this.productId = productId;
    this.trayIds = new ArrayList<>();
  }

  public void setPackedTime(DateTime packedTime)
  {
    this.packedTime = packedTime;
  }

  public void setDestination(String destination)
  {
    this.destination = destination;
  }

  public int getProductId()
  {
    return productId;
  }

  public DateTime getPackedTime()
  {
    return packedTime;
  }

  public String getDestination()
  {
    return destination;
  }

  public List<Integer> getTrayIds()
  {
    return Collections.unmodifiableList(trayIds);
  }

  public void setTrayId(int trayId)
  {
    trayIds.add(trayId);
  }

  public boolean isRecalled()
  {
    return recalledAt != null;
  }

  public DateTime getRecalledAt()
  {
    return recalledAt;
  }

  public String getRecallReason()
  {
    return recallReason;
  }

  /**
   * Marks the product as recalled. A product can only be recalled once.
   *
   * @param reason why it was recalled - may be null
   */
  public void recall(DateTime recalledAt, String reason)
  {
    if (recalledAt == null)
    {
      throw new IllegalArgumentException("recalledAt cannot be null");
    }
    if (isRecalled())
    {
      throw new IllegalStateException("Product " + productId + " has already been recalled");
    }
    this.recalledAt = recalledAt;
    this.recallReason = reason;
  }

  public abstract ProductCategory getProductCategory();
}
