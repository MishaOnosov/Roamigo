// AI assistance was used for implementation support.
package com.swent.roamigo.model.place

import com.swent.roamigo.model.place.ActivityCategory.FOOD_AND_DRINK
import com.swent.roamigo.model.place.ActivityCategory.MUSEUMS
import com.swent.roamigo.model.place.ActivityCategory.NIGHTLIFE
import com.swent.roamigo.model.place.ActivityCategory.OTHER
import com.swent.roamigo.model.place.ActivityCategory.PARKS_AND_NATURE
import com.swent.roamigo.model.place.ActivityCategory.SHOPPING
import com.swent.roamigo.model.place.ActivityCategory.SIGHTS
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityCategoryTest {
  private fun assertDescribed(expected: ActivityCategory, name: String, description: String) =
      assertEquals("$name: $description", expected, categorizeActivity(name, description))

  @Test
  fun descriptionsNameEachCategory() {
    assertDescribed(SIGHTS, "Eiffel Tower", "Wrought-iron lattice tower in Paris, France")
    assertDescribed(MUSEUMS, "Louvre", "Art museum in Paris, France")
    assertDescribed(FOOD_AND_DRINK, "Angelina", "Tea house and patisserie in Paris")
    assertDescribed(NIGHTLIFE, "Moulin Rouge", "Cabaret in Paris")
    assertDescribed(PARKS_AND_NATURE, "Englischer Garten", "Public park in Munich")
    assertDescribed(SHOPPING, "Le Bon Marché", "Department store in Paris")
  }

  @Test
  fun aPlaceThatIsTwoThingsFollowsTheOrderOfTheWords() {
    assertDescribed(MUSEUMS, "Louvre", "Former royal palace, now a museum")
    assertDescribed(FOOD_AND_DRINK, "Chinese Tower", "Beer garden in Munich")
    assertDescribed(FOOD_AND_DRINK, "Time Out", "Food market in Lisbon")
    assertDescribed(PARKS_AND_NATURE, "Schlosspark", "Palace gardens")
  }

  @Test
  fun whereAPlaceIsDoesNotSayWhatItIs() {
    assertDescribed(SIGHTS, "Monopteros", "Temple in a park")
    assertDescribed(MUSEUMS, "Orsay", "Museum on the river bank")
    assertDescribed(SIGHTS, "Old Peter", "Church near the market")
  }

  @Test
  fun theNameIsUsedWithoutADescriptionIgnoringAccentsAndCase() {
    assertEquals(MUSEUMS, categorizeActivity("MUSÉE d'Orsay"))
    assertEquals(PARKS_AND_NATURE, categorizeActivity("Jardin du Luxembourg"))
    assertEquals(FOOD_AND_DRINK, categorizeActivity("Café de Flore", "Historic institution"))
  }

  @Test
  fun unknownPlacesAreOther() {
    assertEquals(OTHER, categorizeActivity("Le Marais"))
    assertEquals(OTHER, categorizeActivity(""))
    assertEquals(OTHER, categorizeActivity("Dinner with Sam", "  "))
  }

  @Test
  fun aCategoryWordInsideAnotherWordDoesNotCount() {
    assertEquals(OTHER, categorizeActivity("Barbès"))
    assertEquals(OTHER, categorizeActivity("Parkour meetup"))
  }

  @Test
  fun placesThatOnlyBorrowACategoryWordAreOther() {
    assertEquals(OTHER, categorizeActivity("Park Hotel"))
    assertEquals(OTHER, categorizeActivity("Museum station"))
    assertDescribed(OTHER, "Europa-Park", "Theme park in Germany")
    assertDescribed(OTHER, "Madison Square Garden", "Arena in New York City")
  }

  @Test
  fun theProviderCategoryComesFirstUnlessItOnlySaysSight() {
    assertEquals(NIGHTLIFE, categorizeActivity("The Garden", providerCategory = "bar"))
    assertEquals(
        FOOD_AND_DRINK,
        categorizeActivity("Chez Paul", providerCategory = "food_and_drink"),
    )
    assertEquals(
        MUSEUMS,
        categorizeActivity("Orsay", "Art museum", providerCategory = "tourist_attraction"),
    )
    assertEquals(SIGHTS, categorizeActivity("Orsay", providerCategory = "tourist_attraction"))
    assertEquals(PARKS_AND_NATURE, categorizeActivity("Hyde Park", providerCategory = "outdoors"))
  }
}
