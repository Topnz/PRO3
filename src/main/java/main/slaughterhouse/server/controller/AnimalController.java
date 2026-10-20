package main.slaughterhouse.server.controller;

import main.slaughterhouse.domain.Animal;
import main.slaughterhouse.server.service.AnimalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


public class AnimalController
{
  private final AnimalService animalService;

  public AnimalController(AnimalService animalService)
  {
    this.animalService = animalService;
  }

  @GetMapping
  public List<Animal> getAllAnimals(
      @RequestParam int page,
      @RequestParam int size)
  {
    return animalService.findAll(page, size);
  }



  @GetMapping("/animals")
  public synchronized ResponseEntity<Animal[]> findAll()
  {
    Animal[] allAnimals = animals.findAll();
    for( Animals a: allAnimals ) {
      a.add(linkTo(methodOn(AnimalController.class).getAnimal(a.getById())).withSelfRel());
    }

    return new ResponseEntity<Animal[]>( allAnimals, HttpStatus.OK );
  }

  @GetMapping("/animal/{id}")
  public ResponseEntity<Animal> findAnimalById( @PathVariable(value = "id") int id)
  {
    Animal a = animals.findAnimalPlanet( id );

    if( a == null )
      return new ResponseEntity<Animal>( HttpStatus.NOT_FOUND );
    else {
      a.add( linkTo( methodOn( AnimalController.class ).getAnimal( id ) ).withSelfRel() );
      a.add( linkTo( methodOn( AnimalController.class ).getAllAnimals() ).withRel( "all" ) );

      return new ResponseEntity<Animal>(a, HttpStatus.OK);
    }
  }




}
