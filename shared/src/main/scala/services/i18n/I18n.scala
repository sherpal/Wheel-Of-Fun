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

  // --- Common ---

  def cancel: String
  def save: String
  def delete: String
  def retry: String
  def home: String
  def nameRequired: String

  /** "3 activités" */
  def activityCount(count: Int): String
  def categories: String
  def tags: String
  def allCategories: String

  // --- The spreadsheet ---

  def spreadsheetExplanation: String
  def createSpreadsheet: String
  def creatingSpreadsheet: String
  def orUseExistingSpreadsheet: String
  def spreadsheetUrlPlaceholder: String
  def useSpreadsheet: String
  def notASpreadsheetUrl: String
  def chooseAnotherSpreadsheet: String
  def loadingActivities: String
  def cannotLoadActivities(reason: String): String
  def saving: String
  def saved: String
  def cannotSave: String

  // --- Home ---

  def spinTheWheel: String

  // --- Preparing the draw ---

  def prepareTheDraw: String
  def savedWheels: String
  def deleteWheel(name: String): String
  def deleteWheelTitle: String
  def confirmDeleteWheel(name: String): String

  /** Over the sub-categories of a selected category. */
  def onlySubCategories(category: String): String
  def allTags: String
  def anyTag: String
  def eligibleActivities(count: Int): String
  def noEligibleActivity: String
  def saveAsWheel: String
  def letsGo: String

  // --- The wheel ---

  def changeCriteria: String
  def spin: String
  def noActivityLeft: String

  /** The activities drawn before, which the wheel no longer has. */
  def excludedActivities(names: String): String
  def putThemBack: String
  def andTheWinnerIs: String
  def aboutMinutes(minutes: Int): String
  def spinAgain: String
  def spinAgainWithout: String
}

object I18n {

  /** The language of the app. */
  val current: I18n = FrenchI18n
}
