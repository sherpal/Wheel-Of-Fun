package services.i18n

/** The texts of the UI, in one language (one implementation per language: only French, for now).
  */
trait I18n {

  def appTitle: String
  def fullscreenHint: String
}

object I18n {

  /** The language of the app. */
  val current: I18n = FrenchI18n
}
