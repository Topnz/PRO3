package main.slaughterhouse.server.controller;

import jakarta.validation.Valid;
import main.slaughterhouse.domain.TrayUsage;
import main.slaughterhouse.server.assembler.ProductModelAssembler;
import main.slaughterhouse.server.assembler.model.ProductModel;
import main.slaughterhouse.server.controller.request.CreateProductRequest;
import main.slaughterhouse.server.service.ProductServiceInterface;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ProductController
{
  private final ProductServiceInterface productService;
  private final ProductModelAssembler productModelAssembler;

  public ProductController(ProductServiceInterface productService,
      ProductModelAssembler productModelAssembler)
  {
    this.productService = productService;
    this.productModelAssembler = productModelAssembler;
  }

  // ---------- Read ----------

  @GetMapping("/products/{id}")
  public ResponseEntity<ProductModel> getProduct(@PathVariable int id)
  {
    return productService.findProductById(id)
        .map(productModelAssembler::toModel)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  // ---------- Create ----------

  @PostMapping("/products")
  public ResponseEntity<ProductModel> createProduct(
      @Valid @RequestBody CreateProductRequest request)
  {
    ProductModel productModel = productModelAssembler.toModel(
        productService.createProduct(
            request.productCategory(),
            request.destination(),
            request.trays().stream()
                .map(tray -> new TrayUsage(tray.trayId(), tray.quantity()))
                .toList(),
            request.animalType(),
            request.partType(),
            request.quantity()));

    return ResponseEntity.created(
            productModel.getRequiredLink(IanaLinkRelations.SELF).toUri())
        .body(productModel);
  }
}