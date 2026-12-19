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
}
