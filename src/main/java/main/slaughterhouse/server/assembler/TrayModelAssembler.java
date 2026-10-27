package main.slaughterhouse.server.assembler;

import main.slaughterhouse.domain.Part;
import main.slaughterhouse.domain.Tray;
import main.slaughterhouse.server.assembler.model.TrayModel;
import main.slaughterhouse.server.controller.PartController;
import main.slaughterhouse.server.controller.TrayController;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Tray -> TrayModel with links to itself, the parts on it and all trays.
 */
@Component
public class TrayModelAssembler implements RepresentationModelAssembler<Tray, TrayModel>
{
  @Override
  public TrayModel toModel(Tray tray)
  {
    return new TrayModel(tray.getTrayId(), tray.getPartType(), tray.getMaxWeight(),
        tray.getCurrentWeight(), tray.getParts().stream().map(Part::getPartId).toList())
        .add(linkTo(methodOn(TrayController.class).getTray(tray.getTrayId())).withSelfRel())
        .add(linkTo(methodOn(PartController.class).getPartsByTray(tray.getTrayId()))
            .withRel("parts"))
        .add(linkTo(methodOn(TrayController.class).getTrays()).withRel("trays"));
  }
}
