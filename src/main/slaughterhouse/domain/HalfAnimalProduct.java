package main.slaughterhouse.domain;

import java.util.ArrayList;

public class HalfAnimalProduct extends Product
{
  private final AnimalType animalType;
  private final ArrayList<PartType> requiredPartTypes;

  public HalfAnimalProduct(int productId, AnimalType animalType)
  {
    super(productId);

    this.animalType = animalType;
    requiredPartTypes = new ArrayList<>();

    switch (animalType)
    {
      case PIG:
        requiredPartTypes.add(PartType.PORK_SHOULDER);
        requiredPartTypes.add(PartType.PORK_LOIN);
        requiredPartTypes.add(PartType.PORK_BELLY);
        requiredPartTypes.add(PartType.PORK_HAM);
        requiredPartTypes.add(PartType.PORK_HOCK);
        requiredPartTypes.add(PartType.PORK_SPARE_RIBS);
        break;

      case COW:
        requiredPartTypes.add(PartType.BEEF_CHUCK);
        requiredPartTypes.add(PartType.BEEF_RIB);
        requiredPartTypes.add(PartType.BEEF_SIRLOIN);
        requiredPartTypes.add(PartType.BEEF_ROUND);
        requiredPartTypes.add(PartType.BEEF_BRISKET);
        requiredPartTypes.add(PartType.BEEF_SHANK);
        break;

      case CHICKEN:
        requiredPartTypes.add(PartType.CHICKEN_BREAST);
        requiredPartTypes.add(PartType.CHICKEN_THIGH);
        requiredPartTypes.add(PartType.CHICKEN_DRUMSTICK);
        requiredPartTypes.add(PartType.CHICKEN_WING);
        break;

      case LAMB:
        requiredPartTypes.add(PartType.LAMB_LEG);
        requiredPartTypes.add(PartType.LAMB_SHOULDER);
        requiredPartTypes.add(PartType.LAMB_LOIN);
        requiredPartTypes.add(PartType.LAMB_RACK);
        requiredPartTypes.add(PartType.LAMB_BREAST);
        break;

      default:
        throw new IllegalArgumentException("Unknown animal type: " + animalType);
    }
  }

  public AnimalType getAnimalType()
  {
    return animalType;
  }

  public ArrayList<PartType> getRequiredPartTypes()
  {
    return requiredPartTypes;
  }

  @Override
  public ProductCategory getProductCategory()
  {
    return ProductCategory.HALF_ANIMAL_PRODUCT;
  }
}
