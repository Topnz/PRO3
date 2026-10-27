package main.slaughterhouse.server.controller;

import jakarta.validation.Valid;
import main.slaughterhouse.domain.PartType;
import main.slaughterhouse.server.assembler.TrayModelAssembler;
import main.slaughterhouse.server.assembler.model.TrayModel;
import main.slaughterhouse.server.controller.request.CreateTrayRequest;
import main.slaughterhouse.server.service.TrayServiceInterface;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Station 2: the trays parts are put on. /api/trays
 */
@RestController
@RequestMapping("/api")
public class TrayController
{
  private final TrayServiceInterface trayService;
  private final TrayModelAssembler trayModelAssembler;

  public TrayController(TrayServiceInterface trayService, TrayModelAssembler trayModelAssembler)
  {
    this.trayService = trayService;
    this.trayModelAssembler = trayModelAssembler;
  }

  // ---------- Read ----------

  @GetMapping("/trays")
  public ResponseEntity<CollectionModel<TrayModel>> getTrays()
  {
    return ResponseEntity.ok(
        trayModelAssembler.toCollectionModel(trayService.findAll())
            .add(linkTo(methodOn(TrayController.class).getTrays()).withSelfRel()));
  }

  @GetMapping(value = "/trays", params = "partType")
  public ResponseEntity<CollectionModel<TrayModel>> getTraysByPartType(
      @RequestParam PartType partType)
  {
    return ResponseEntity.ok(
        trayModelAssembler.toCollectionModel(trayService.findByPartType(partType))
            .add(linkTo(methodOn(TrayController.class).getTraysByPartType(partType))
                .withSelfRel()));
  }

  @GetMapping("/trays/{id}")
  public ResponseEntity<TrayModel> getTray(@PathVariable int id)
  {
    return trayService.findTrayById(id)
        .map(trayModelAssembler::toModel)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  // ---------- Create ----------

  @PostMapping("/trays")
  public ResponseEntity<TrayModel> createTray(@Valid @RequestBody CreateTrayRequest request)
  {
    TrayModel trayModel = trayModelAssembler.toModel(
        trayService.createTray(request.maxWeight(), request.partType()));
    return ResponseEntity.created(trayModel.getRequiredLink(IanaLinkRelations.SELF).toUri())
        .body(trayModel);
  }

  // ---------- Delete ----------

  @DeleteMapping("/trays/{id}")
  public ResponseEntity<Void> deleteTray(@PathVariable int id)
  {
    if (trayService.findTrayById(id).isEmpty())
      return ResponseEntity.notFound().build();

    trayService.deleteTray(id);
    return ResponseEntity.noContent().build();
  }
}
