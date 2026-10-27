package main.slaughterhouse.domain;

import com.google.type.DateTime;

public class Part
{
  private final int partId;
  private final int animalId;
  private float partWeight;
  private final PartType partType;
  private final DateTime registrationTime;
  // The tray the part lies in - null when it is not on a tray.
  private Integer trayId;

  public Part(int partId, int animalId, float partWeight, PartType partType,
      DateTime registrationTime)
  {
    this.partId = partId;
    this.animalId = animalId;
    this.partWeight = partWeight;
    this.partType = partType;
    this.registrationTime = registrationTime;
  }

  public void setPartWeight(float partWeight)
  {
    this.partWeight = partWeight;
  }

  public int getPartId()
  {
    return partId;
  }

  public int getAnimalId()
  {
    return animalId;
  }

  public float getPartWeight()
  {
    return partWeight;
  }

  public PartType getPartType()
  {
    return partType;
  }

  public DateTime getRegistrationTime()
  {
    return registrationTime;
  }

  public Integer getTrayId()
  {
    return trayId;
  }

  public void setTrayId(Integer trayId)
  {
    this.trayId = trayId;
  }
}
