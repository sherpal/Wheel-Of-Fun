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

  override def cancel: String       = "Annuler"
  override def save: String         = "Enregistrer"
  override def delete: String       = "Supprimer"
  override def retry: String        = "Réessayer"
  override def home: String         = "Accueil"
  override def nameRequired: String = "Le nom est obligatoire."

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
  override def saving: String     = "Enregistrement…"
  override def saved: String      = "Tout est enregistré"
  override def cannotSave: String = "L'enregistrement a échoué"

  // --- Home ---

  override def spinTheWheel: String = "Tourner la roue !"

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

  override def changeCriteria: String                    = "Changer les critères"
  override def spin: String                              = "Tourner !"
  override def noActivityLeft: String                    = "Toutes les activités ont été écartées !"
  override def excludedActivities(names: String): String = s"Déjà tirées, écartées : $names"
  override def putThemBack: String                       = "Les remettre dans la roue"
  override def andTheWinnerIs: String                    = "La roue a choisi…"
  override def aboutMinutes(minutes: Int): String =
    if minutes < 60 then s"Environ $minutes minutes"
    else if minutes % 60 == 0 then s"Environ ${minutes / 60} h"
    else s"Environ ${minutes / 60} h ${minutes % 60}"
  override def spinAgain: String        = "Encore un tour !"
  override def spinAgainWithout: String = "Relancer sans cette activité"
}
