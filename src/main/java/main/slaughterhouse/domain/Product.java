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

  public abstract ProductCategory getProductCategory();
}
