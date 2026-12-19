package services.i18n

/** The texts of the UI, in one language (one implementation per language: only French, for now).
  */
trait I18n {

  def appTitle: String
  def fullscreenHint: String

  // --- Google ---

  /** To give the OAuth client's file (see the README), which the app does not have yet. */
  def googleClientMissing: String
  def chooseGoogleClientFile: String
  def cannotReadFile(error: String): String
  def notAGoogleClientFile: String
  def googleClientInvalid(error: String): String
  def signInWithGoogle: String
  def signingInWithGoogle: String
  def signedInWithGoogle: String
  def notSignedInWithGoogle: String
  def googleSignInFailed(reason: String): String

  /** In the browser, once it came back to the app after signing in. */
  def googleSignInPage: String
}

object I18n {

  /** The language of the app. */
  val current: I18n = FrenchI18n
}
