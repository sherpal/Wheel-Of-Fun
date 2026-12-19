package models

/** Comparing and searching the names the parents type, whatever their case and accents.
  *
  * In the LÖVE app, strings are UTF-8 bytes: the accented letters are replaced as substrings, which
  * works on the JVM (characters) as well as on Lua (bytes).
  */
object Text {

  private val accents = Seq(
    "à" -> "a",
    "â" -> "a",
    "ä" -> "a",
    "á" -> "a",
    "é" -> "e",
    "è" -> "e",
    "ê" -> "e",
    "ë" -> "e",
    "î" -> "i",
    "ï" -> "i",
    "í" -> "i",
    "ô" -> "o",
    "ö" -> "o",
    "ó" -> "o",
    "ù" -> "u",
    "û" -> "u",
    "ü" -> "u",
    "ú" -> "u",
    "ÿ" -> "y",
    "ç" -> "c",
    "ñ" -> "n",
    "œ" -> "oe",
    "æ" -> "ae",
    "À" -> "a",
    "Â" -> "a",
    "Ä" -> "a",
    "É" -> "e",
    "È" -> "e",
    "Ê" -> "e",
    "Ë" -> "e",
    "Î" -> "i",
    "Ï" -> "i",
    "Ô" -> "o",
    "Ö" -> "o",
    "Ù" -> "u",
    "Û" -> "u",
    "Ü" -> "u",
    "Ç" -> "c",
    "Œ" -> "oe",
    "Æ" -> "ae"
  )

  /** Lower case, without accents, with single spaces and without spaces around: " Jeux de Société "
    * and "jeux de societe" are the same name.
    */
  def normalize(text: String): String = {
    val plain = accents.foldLeft(text) { case (t, (accented, letter)) =>
      t.replace(accented, letter)
    }
    plain.toLowerCase.split(' ').filter(_.nonEmpty).mkString(" ")
  }

  def sameName(a: String, b: String): Boolean = normalize(a) == normalize(b)

  /** To sort names alphabetically, accented letters among the others. */
  def sortKey(text: String): String = normalize(text)

  /** Whether `text` contains each word of `query` (the empty query is in every text). */
  def matches(text: String, query: String): Boolean = {
    val normalized = normalize(text)
    normalize(query).split(' ').filter(_.nonEmpty).forall(normalized.contains)
  }

  /** A name as typed, cleaned: without spaces around, single spaces, and without the characters
    * that separate names in the spreadsheet (commas, and ">" between a category and its
    * sub-category).
    */
  def cleanName(name: String): String =
    name.replace(',', ' ').replace('>', ' ').split(' ').filter(_.nonEmpty).mkString(" ")
}
