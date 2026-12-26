// AI assistance was used for implementation support.
package com.swent.roamigo.model.place


/** What kind of outing a place is, in the order the groups are listed. */
enum class ActivityCategory {
  SIGHTS,
  MUSEUMS,
  FOOD_AND_DRINK,
  NIGHTLIFE,
  PARKS_AND_NATURE,
  SHOPPING,
  OTHER,
}

/**
 * The category of a place called [name]. [description] is Wikipedia's one-line description of it,
 * such as "Art museum in Paris", and [providerCategory] what the place search calls it, such as
 * [PlaceCandidate.category]. Both are optional.
 *
 * The provider is trusted first, then the description, then the name, except that a provider which
 * only says "sight" gives way to a more precise description. A place that matches nothing is
 * [ActivityCategory.OTHER]: the words are English, with a few common French, Italian and Spanish
 * ones, so this is a best guess and not a fact about the place.
 */
fun categorizeActivity(
    name: String,
    description: String? = null,
    providerCategory: String? = null,
): ActivityCategory {
  val provider = providerCategory?.let { categoryIn(words(it)) }
  if (provider != null && provider != ActivityCategory.SIGHTS) return provider
  // What follows a preposition says where the place is, not what it is: a "tower in a park" is
  // not a park.
  val described = description?.let { categoryIn(words(it).substringBeforeLocation()) }
  return described ?: provider ?: categoryIn(words(name)) ?: ActivityCategory.OTHER
}

/** [text] with its accents as separate combining marks (Unicode NFD). */
expect fun decomposed(text: String): String

/** The lower-case words of [text] without accents, each between two spaces. */
private fun words(text: String): String =
    decomposed(text)
        .replace(ACCENTS, "")
        .lowercase()
        .split(NOT_A_LETTER)
        .filter { it.isNotEmpty() }
        .joinToString(" ", prefix = " ", postfix = " ")

private fun String.substringBeforeLocation(): String {
  val end = LOCATION_WORDS.map { indexOf(" $it ") }.filter { it >= 0 }.minOrNull()
  return if (end == null) this else substring(0, end + 1)
}

/** The category the [words] name, or `null` when they name none. */
private fun categoryIn(words: String): ActivityCategory? {
  // These hold a category word without being that kind of outing, such as a "Park Hotel".
  if (NOT_GROUPED.any { words.contains(" $it ") }) return ActivityCategory.OTHER
  return KEYWORDS.firstOrNull { (_, keywords) -> keywords.any { words.contains(" $it ") } }?.first
}

private val ACCENTS = Regex("\\p{Mn}+")
private val NOT_A_LETTER = Regex("[^\\p{L}]+")
private val LOCATION_WORDS = listOf("in", "on", "at", "near", "next", "by", "beside", "overlooking")

private val NOT_GROUPED =
    listOf(
        "hotel",
        "hostel",
        "station",
        "airport",
        "hospital",
        "school",
        "university",
        "company",
        "car park",
        "parking",
        "theme park",
        "amusement park",
        "stadium",
        "arena",
    )

// The first match wins, so the order settles places that are two things: a palace that is now a
// museum is a museum, a beer garden is for drinks, and the gardens of a palace are a park.
private val KEYWORDS =
    listOf(
        ActivityCategory.MUSEUMS to
            listOf("museum", "museums", "musee", "museo", "gallery", "art centre", "art center"),
        ActivityCategory.FOOD_AND_DRINK to
            listOf(
                "restaurant",
                "cafe",
                "coffee",
                "coffee house",
                "coffeehouse",
                "bakery",
                "brasserie",
                "bistro",
                "trattoria",
                "brewery",
                "winery",
                "beer garden",
                "beer hall",
                "food",
                "food hall",
                "food market",
                "patisserie",
                "gelateria",
            ),
        ActivityCategory.NIGHTLIFE to
            listOf(
                "bar",
                "pub",
                "nightclub",
                "night club",
                "nightlife",
                "jazz club",
                "cabaret",
                "lounge",
                "discotheque",
            ),
        ActivityCategory.SHOPPING to
            listOf(
                "shop",
                "shops",
                "shopping",
                "store",
                "mall",
                "market",
                "marche",
                "mercado",
                "bazaar",
                "boutique",
                "arcade",
            ),
        ActivityCategory.PARKS_AND_NATURE to
            listOf(
                "park",
                "parc",
                "garden",
                "gardens",
                "jardin",
                "forest",
                "woodland",
                "lake",
                "river",
                "beach",
                "mountain",
                "waterfall",
                "island",
                "nature reserve",
                "zoo",
            ),
        ActivityCategory.SIGHTS to
            listOf(
                "monument",
                "memorial",
                "landmark",
                "tourist attraction",
                "historic site",
                "cathedral",
                "cathedrale",
                "church",
                "basilica",
                "basilique",
                "chapel",
                "abbey",
                "temple",
                "shrine",
                "mosque",
                "synagogue",
                "palace",
                "castle",
                "chateau",
                "fort",
                "fortress",
                "tower",
                "bridge",
                "square",
                "arch",
                "opera house",
                "neighbourhood",
                "neighborhood",
                "quarter",
                "district",
                "old town",
                "ruins",
                "concentration camp",
            ),
    )
