package main.slaughterhouse.domain;

import java.util.ArrayList;

public class Tray
{
  private int trayId;
  private float maxWeight;
  private PartType partType;
  private int amountOfParts;
  private final ArrayList<Part> parts;


  public ArrayList<Part> getParts()
  {
    return parts;
  }

  public Tray(int trayId, float maxWeight, PartType partType)
  {
    this.trayId = trayId;
    this.maxWeight = maxWeight;
    this.partType = partType;
    this.amountOfParts = 0;
    this.parts = new ArrayList<>();
  }

  public void setMaxWeight(float maxWeight)
  {
    this.maxWeight = maxWeight;
  }

  public void setPartType(PartType partType)
  {
    this.partType = partType;
  }

  public int getTrayId()
  {
    return trayId;
  }

  public float getMaxWeight()
  {
    return maxWeight;
  }

  public PartType getPartType()
  {
    return partType;
  }

  public int getAmountOfParts()
  {
    return amountOfParts;
  }

  public void addPart(Part part)
  {
    if (part.getPartType() != partType)
    {
      throw new IllegalArgumentException(
          "Part type " + part.getPartType() + " does not match tray part type " + partType);
    }

    parts.add(part);
    amountOfParts = parts.size();
  }

  public void removePart(Part part)
  {
    parts.remove(part);
    amountOfParts = parts.size();
  }

  public float getCurrentWeight()
  {
    float currentWeight = 0;

    for (Part part : parts)
    {
      currentWeight += part.getPartWeight();
    }

    return currentWeight;
  }
}
