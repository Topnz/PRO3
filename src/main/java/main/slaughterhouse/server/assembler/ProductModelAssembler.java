package main.slaughterhouse.server.assembler;

import main.slaughterhouse.domain.HalfAnimalProduct;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.domain.Product;
import main.slaughterhouse.domain.RepackProduct;
import main.slaughterhouse.domain.AnimalType;
import main.slaughterhouse.server.assembler.model.ProductModel;
import main.slaughterhouse.server.controller.ProductController;
import main.slaughterhouse.server.controller.TrayController;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static main.slaughterhouse.server.controller.TimeMapper.toLocalDateTime;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Product -> ProductModel with links to itself and its trays.
 */
@Component
public class ProductModelAssembler
    implements RepresentationModelAssembler<Product, ProductModel>
{
  @Override
  public ProductModel toModel(Product product)
  {
    AnimalType animalType = null;
    PartType partType = null;
    Integer quantity = null;

    if (product instanceof HalfAnimalProduct halfAnimalProduct)
    {
      animalType = halfAnimalProduct.getAnimalType();
    }
    else if (product instanceof RepackProduct repackProduct)
    {
      partType = repackProduct.getPartType();
      quantity = repackProduct.getQuantity();
    }

    List<Integer> trayIds = product.getTrayIds();

    ProductModel model = new ProductModel(
        product.getProductId(),
        product.getProductCategory(),
        toLocalDateTime(product.getPackedTime()),
        product.getDestination(),
        trayIds,
        animalType,
        partType,
        quantity,
        toLocalDateTime(product.getRecalledAt()),
        product.getRecallReason())
        .add(linkTo(methodOn(ProductController.class)
            .getProduct(product.getProductId())).withSelfRel());

    for (int trayId : trayIds)
    {
      model.add(linkTo(methodOn(TrayController.class)
          .getTray(trayId)).withRel("tray"));
    }

    return model;
  }
}