package main.slaughterhouse.server.assembler;
import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.server.assembler.model.AnimalModel;
import main.slaughterhouse.server.controller.AnimalController;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component public class AnimalModelAssembler
    implements RepresentationModelAssembler<Animal, AnimalModel>
  {
    @Override public AnimalModel toModel(Animal animal)
    {
      return new AnimalModel(animal.getAnimalId(), animal.getArrivalTime(),
          animal.getSpecies(), animal.getRegistrationTime(),
          animal.getWeight(), animal.getOrigin()
          .add(linkTo(
              methodOn(AnimalController.class).getAnimalId(animal.getAnimalId())).withSelfRel())
          .add(linkTo(methodOn(AnimalController.class).getArrivalTime()).withRel(
              "cities"))
          .add(linkTo(methodOn(CountryController.class).getCountry(
              animal.getCountry().getCode())).withRel("country"));

    }
  }

}
