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

  def ok: String
  def cancel: String
  def save: String
  def add: String
  def edit: String
  def rename: String
  def delete: String
  def duplicate: String
  def retry: String
  def home: String
  def none: String
  def nameRequired: String
  def nameTaken: String

  /** Creates a new category or sub-category (both feminine, in French). */
  def createNew: String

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
  def keptInSpreadsheet: String
  def openSpreadsheet: String
  def saving: String
  def saved: String
  def cannotSave: String

  // --- Home ---

  def spinTheWheel: String
  def manageActivities: String

  // --- Back-office ---

  def parentsArea: String
  def activities: String
  def search: String
  def allStatuses: String
  def activeOnes: String
  def inactiveOnes: String

  /** How many activities the filters show, among all of them. */
  def activitiesShown(shown: Int, total: Int): String
  def noMatchingActivity: String
  def active: String
  def inactive: String

  /** In the list of the activities: "Poids 3". */
  def weightShort(weight: Int): String

  /** The name of a copy of an activity. */
  def copyOf(name: String): String
  def deleteActivity: String
  def confirmDeleteActivity(name: String): String

  // the form of an activity
  def newActivity: String
  def editActivity: String
  def name: String
  def namePlaceholder: String
  def category: String
  def categoryRequired: String
  def subCategory: String
  def image: String
  def imagePlaceholder: String
  def chooseImage: String

  /** The kind of files of the dialog that chooses an image. */
  def images: String
  def description: String
  def descriptionPlaceholder: String
  def duration: String
  def minutes: String
  def weight: String
  def weightExplanation: String
  def status: String
  def activeExplanation: String

  // categories, sub-categories and tags
  def newCategory: String
  def noCategory: String
  def renameCategory: String
  def deleteCategory: String
  def confirmDeleteCategory(name: String): String
  def categoryHasActivities(name: String, count: Int): String
  def newSubCategory: String
  def newSubCategoryOf(category: String): String
  def renameSubCategory: String
  def deleteSubCategory: String
  def confirmDeleteSubCategory(name: String, activities: Int): String
  def newTag: String
  def noTag: String
  def renameTag: String
  def deleteTag: String
  def confirmDeleteTag(name: String, activities: Int): String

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
  def noCategoryLeft: String

  /** What was drawn before, and the wheel no longer has. */
  def excludedFromWheel(names: String): String
  def putThemBack: String
  def andTheWinnerIs: String
  def aboutMinutes(minutes: Int): String
  def spinAgain: String
  def spinAgainWithout: String

  // the wheel of the categories
  def categoryWheel: String
  def backToCategoryWheel: String
  def spinAgainWithoutCategory: String

  /** Goes to the wheel of the activities of the category drawn. */
  def spinActivitiesOf(count: Int): String
}

object I18n {

  /** The language of the app. */
  val current: I18n = FrenchI18n
}
