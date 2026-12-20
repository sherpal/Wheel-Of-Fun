package services.i18n

object FrenchI18n extends I18n {

  override def appTitle: String       = "La roue des activités"
  override def fullscreenHint: String = "F11 : plein écran"

  // --- Google ---

  override def googleClientMissing: String =
    "Pour utiliser Google Sheets, choisissez le fichier du client OAuth de Google (de type « Application de bureau », téléchargé depuis la console Google Cloud), ou glissez-le sur cette fenêtre."
  override def chooseGoogleClientFile: String = "Choisir le fichier du client…"
  override def cannotReadFile(error: String): String =
    s"Impossible de lire le fichier : $error"
  override def notAGoogleClientFile: String =
    "ce n'est pas le fichier d'un client OAuth de type « Application de bureau »"
  override def googleClientInvalid(error: String): String =
    s"Le fichier du client OAuth de Google est invalide : $error"
  override def signInWithGoogle: String      = "Se connecter à Google"
  override def signingInWithGoogle: String =
    "Connexion à Google, dans le navigateur… (en cas de souci, cliquez à nouveau pour recommencer)"
  override def signedInWithGoogle: String    = "Connecté à Google"
  override def notSignedInWithGoogle: String = "Vous n'êtes pas (ou plus) connecté à Google."
  override def googleSignInFailed(reason: String): String =
    s"La connexion à Google a échoué : $reason"

  override def googleSignInPage: String =
    "C'est fait ! Vous pouvez fermer cette fenêtre et revenir à la roue des activités."

  // --- Common ---

  override def ok: String           = "OK"
  override def cancel: String       = "Annuler"
  override def save: String         = "Enregistrer"
  override def add: String          = "Ajouter"
  override def edit: String         = "Modifier"
  override def rename: String       = "Renommer"
  override def delete: String       = "Supprimer"
  override def duplicate: String    = "Dupliquer"
  override def retry: String        = "Réessayer"
  override def home: String         = "Accueil"
  override def none: String         = "(aucune)"
  override def nameRequired: String = "Le nom est obligatoire."
  override def nameTaken: String    = "Ce nom existe déjà."
  override def createNew: String    = "Nouvelle…"

  override def activityCount(count: Int): String =
    if count <= 1 then s"$count activité" else s"$count activités"
  override def categories: String    = "Catégories"
  override def tags: String          = "Tags"
  override def allCategories: String = "Toutes les catégories"

  // --- The spreadsheet ---

  override def spreadsheetExplanation: String =
    "Les activités sont enregistrées dans un classeur Google Sheets, que vous pouvez aussi ouvrir et modifier vous-même. Créez-en un nouveau (avec quelques exemples pour commencer), ou utilisez un classeur que vous avez déjà."
  override def createSpreadsheet: String   = "Créer un nouveau classeur"
  override def creatingSpreadsheet: String = "Création du classeur…"
  override def orUseExistingSpreadsheet: String =
    "ou collez l'adresse d'un classeur existant :"
  override def spreadsheetUrlPlaceholder: String = "https://docs.google.com/spreadsheets/d/…"
  override def useSpreadsheet: String            = "Utiliser ce classeur"
  override def notASpreadsheetUrl: String =
    "Ce n'est pas l'adresse d'un classeur Google Sheets."
  override def chooseAnotherSpreadsheet: String = "Changer de classeur"
  override def loadingActivities: String        = "Chargement des activités"
  override def cannotLoadActivities(reason: String): String =
    s"Impossible de lire les activités dans le classeur : $reason"
  override def keptInSpreadsheet: String =
    "Les activités sont enregistrées dans un classeur Google Sheets."
  override def openSpreadsheet: String = "Ouvrir le classeur"
  override def saving: String          = "Enregistrement…"
  override def saved: String           = "Tout est enregistré"
  override def cannotSave: String      = "L'enregistrement a échoué"

  // --- Home ---

  override def spinTheWheel: String     = "Tourner la roue !"
  override def manageActivities: String = "Espace parents"

  // --- Back-office ---

  override def parentsArea: String  = "Espace parents"
  override def activities: String   = "Activités"
  override def search: String       = "Rechercher…"
  override def allStatuses: String  = "Toutes"
  override def activeOnes: String   = "Actives"
  override def inactiveOnes: String = "Inactives"
  override def activitiesShown(shown: Int, total: Int): String =
    if shown == total then activityCount(total) else s"${activityCount(shown)} sur $total"
  override def noMatchingActivity: String       = "Aucune activité ne correspond."
  override def active: String                   = "Active"
  override def inactive: String                 = "Inactive"
  override def weightShort(weight: Int): String = s"Poids $weight"
  override def copyOf(name: String): String     = s"$name (copie)"
  override def deleteActivity: String           = "Supprimer l'activité"
  override def confirmDeleteActivity(name: String): String =
    s"Supprimer « $name » ? Pour seulement l'écarter des tirages, rendez-la plutôt inactive."

  override def newActivity: String     = "Nouvelle activité"
  override def editActivity: String    = "Modifier l'activité"
  override def name: String            = "Nom"
  override def namePlaceholder: String = "Dobble, peinture, balade en forêt…"
  override def category: String        = "Catégorie"
  override def categoryRequired: String =
    "La catégorie est obligatoire (créez-en une avec « Nouvelle… »)."
  override def subCategory: String            = "Sous-catégorie"
  override def image: String                  = "Image"
  override def imagePlaceholder: String       = "Adresse (https://…) ou fichier de l'ordinateur"
  override def chooseImage: String            = "Choisir un fichier…"
  override def images: String                 = "Images"
  override def description: String            = "Description"
  override def descriptionPlaceholder: String = "Ce qu'il faut savoir, ce qu'il faut prévoir…"
  override def duration: String               = "Durée"
  override def minutes: String                = "minutes (environ)"
  override def weight: String                 = "Pondération"
  override def weightExplanation: String =
    "1 par défaut : une activité de poids 3 sort trois fois plus souvent qu'une de poids 1."
  override def status: String = "Statut"
  override def activeExplanation: String =
    "Active (les activités inactives ne sont jamais tirées)"

  override def newCategory: String                         = "Nouvelle catégorie"
  override def noCategory: String                          = "Aucune catégorie pour l'instant."
  override def renameCategory: String                      = "Renommer la catégorie"
  override def deleteCategory: String                      = "Supprimer la catégorie"
  override def confirmDeleteCategory(name: String): String = s"Supprimer la catégorie « $name » ?"
  override def categoryHasActivities(name: String, count: Int): String =
    s"La catégorie « $name » contient ${activityCount(count)} : changez-les de catégorie (ou supprimez-les) d'abord."
  override def newSubCategory: String = "Nouvelle sous-catégorie"
  override def newSubCategoryOf(category: String): String =
    s"Nouvelle sous-catégorie de « $category »"
  override def renameSubCategory: String = "Renommer la sous-catégorie"
  override def deleteSubCategory: String = "Supprimer la sous-catégorie"
  override def confirmDeleteSubCategory(name: String, activities: Int): String =
    if activities == 0 then s"Supprimer la sous-catégorie « $name » ?"
    else
      s"Supprimer la sous-catégorie « $name » ? Ses ${activityCount(activities)} resteront dans la catégorie, sans sous-catégorie."
  override def newTag: String    = "Nouveau tag"
  override def noTag: String     = "Aucun tag pour l'instant."
  override def renameTag: String = "Renommer le tag"
  override def deleteTag: String = "Supprimer le tag"
  override def confirmDeleteTag(name: String, activities: Int): String =
    if activities == 0 then s"Supprimer le tag « $name » ?"
    else s"Supprimer le tag « $name » ? Il sera retiré de ${activityCount(activities)}."

  // --- Preparing the draw ---

  override def prepareTheDraw: String            = "Préparer le tirage"
  override def savedWheels: String               = "Roues enregistrées"
  override def deleteWheel(name: String): String = s"Supprimer la roue « $name »"
  override def deleteWheelTitle: String          = "Supprimer la roue"
  override def confirmDeleteWheel(name: String): String =
    s"Supprimer la roue « $name » ? Les activités ne sont pas supprimées."
  override def onlySubCategories(category: String): String =
    s"$category : seulement certaines sous-catégories ?"
  override def allTags: String = "Avec tous ces tags (ET)"
  override def anyTag: String  = "Avec au moins un de ces tags (OU)"
  override def eligibleActivities(count: Int): String =
    if count <= 1 then s"$count activité éligible" else s"$count activités éligibles"
  override def noEligibleActivity: String =
    "Aucune activité active ne correspond à ces critères : choisissez d'autres catégories, retirez un tag, ou combinez les tags avec OU."
  override def saveAsWheel: String = "Enregistrer comme roue…"
  override def letsGo: String      = "C'est parti !"

  // --- The wheel ---

  override def changeCriteria: String                   = "Changer les critères"
  override def spin: String                             = "Tourner !"
  override def noActivityLeft: String                   = "Toutes les activités ont été écartées !"
  override def noCategoryLeft: String                   = "Toutes les catégories ont été écartées !"
  override def excludedFromWheel(names: String): String = s"Déjà tirées, écartées : $names"
  override def putThemBack: String                      = "Les remettre dans la roue"
  override def andTheWinnerIs: String                   = "La roue a choisi…"
  override def aboutMinutes(minutes: Int): String =
    if minutes < 60 then s"Environ $minutes minutes"
    else if minutes % 60 == 0 then s"Environ ${minutes / 60} h"
    else s"Environ ${minutes / 60} h ${minutes % 60}"
  override def spinAgain: String        = "Encore un tour !"
  override def spinAgainWithout: String = "Relancer sans cette activité"

  override def categoryWheel: String            = "Roue des catégories"
  override def backToCategoryWheel: String      = "Retour à la roue des catégories"
  override def spinAgainWithoutCategory: String = "Relancer sans cette catégorie"
  override def spinActivitiesOf(count: Int): String =
    if count <= 1 then "Voir son activité" else s"Tourner la roue de ses $count activités"
}
