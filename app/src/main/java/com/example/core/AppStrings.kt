package com.example.core

enum class AppLanguage(val code: String, val label: String, val nativeName: String, val speechLocale: String) {
    FR("fr", "FR", "Français", "fr-FR"),
    ES("es", "ES", "Español", "es-ES"),
    EN("en", "EN", "English", "en-US");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: FR
    }
}

interface LocalizedStrings {
    val language: AppLanguage
    // Auth
    val authTagline: String
    val authSubtitle: String
    val authFeatureDuet: String
    val authFeatureCode: String
    val authFeatureTasks: String
    val authFeatureVisio: String
    val signInWithGoogle: String
    val signingIn: String
    // Nav
    val navDuet: String
    val navTasks: String
    val navCode: String
    val navVisio: String
    // Common
    val save: String
    val cancel: String
    val create: String
    val delete: String
    val edit: String
    val close: String
    val copy: String
    val copied: String
    val share: String
    val retry: String
    val search: String
    val all: String
    val loading: String
    val darkMode: String
    val lightMode: String
    val accountTitle: String
    val languageLabel: String
    val appearanceLabel: String
    val signOut: String
    // Projects
    val projectsTitle: String
    val newProject: String
    val projectNameHint: String
    val projectDescHint: String
    val noProjectsTitle: String
    val noProjectsSubtitle: String
    val createFirstProject: String
    val deleteProjectConfirm: String
    val activeWorkspace: String
    // Duet Chat
    val duetTitle: String
    val duetSubtitle: String
    val duetPlaceholder: String
    val duetContextOn: String
    val duetContextOff: String
    val duetClearChat: String
    val duetStarterPrompts: List<String>
    val saveSnippetToCode: String
    val snippetSaved: String
    val duetWelcomeTitle: String
    val duetWelcomeBody: String
    val thinkingStatus: String
    // Tasks
    val tasksTitle: String
    val addTask: String
    val generateTasksAi: String
    val generateTasksTitle: String
    val generateTasksHint: String
    val generateNow: String
    val statusTodo: String
    val statusInProgress: String
    val statusDone: String
    val priorityLow: String
    val priorityMedium: String
    val priorityHigh: String
    val priorityUrgent: String
    val taskTitleLabel: String
    val taskDescLabel: String
    val taskAssigneeLabel: String
    val tasksEmptyTitle: String
    val tasksEmptySubtitle: String
    val progressLabel: String
    val tasksGeneratedMsg: (Int) -> String
    // Code
    val codeTitle: String
    val addSnippet: String
    val snippetTitleLabel: String
    val snippetLanguageLabel: String
    val snippetCodeLabel: String
    val snippetDescLabel: String
    val codeEmptyTitle: String
    val codeEmptySubtitle: String
    val aiExplain: String
    val aiOptimize: String
    val aiReview: String
    val aiReviewResultTitle: String
    val linesLabel: (Int) -> String
    // Visio
    val visioTitle: String
    val newMeeting: String
    val meetingTitleLabel: String
    val roomCodeLabel: String
    val launchExternalRoom: String
    val cameraOn: String
    val cameraOff: String
    val micOn: String
    val micMuted: String
    val permissionNeededTitle: String
    val permissionNeededBody: String
    val grantPermissions: String
    val meetingNotesLabel: String
    val meetingNotesHint: String
    val dictateNote: String
    val listeningStatus: String
    val summarizeWithAi: String
    val aiSummaryTitle: String
    val endMeeting: String
    val meetingActive: String
    val meetingEnded: String
    val visioEmptyTitle: String
    val visioEmptySubtitle: String
    val shareInvite: String
    val meetingTasksCreatedMsg: (Int) -> String
    val speechUnavailable: String
    val saveNotes: String
    val notesSaved: String
    val inviteTemplate: (String, String, String?) -> String
    val meetingLinkLabel: String
    val meetingLinkPlaceholder: String
    val invalidLinkError: String
    val openMeetingLink: String
    val openGoogleMeet: String
    val chooseProviderTitle: String
    val roomCodeCopied: String
    val providerHintNote: String
    val openCustomLinkHint: String
    // Agent Studio additions
    val greetingPrefix: String
    val agentReadyStatus: String
    val agentThinkingStatus: String
    val agentStreamingStatus: String
    val modeDuet: String
    val modeCode: String
    val modePlan: String
    val modeBrief: String
    val pulseTasks: (Int) -> String
    val pulseCode: (Int) -> String
    val pulseVisio: (Int) -> String
    val extractTasksAction: String
    val askDuetAboutThis: String
    val voicePromptTooltip: String
    val capabilityTitles: List<String>
    val capabilitySubtitles: List<String>
    val openCodeHub: String
    val openTasksBoard: String
    val openVisioStudio: String
    val duetArtifactBadge: String
    // Muse + Groq/Grok clarity additions
    val drawerNewChat: String
    val drawerToolsSection: String
    val drawerSpacesSection: String
    val drawerNewSpace: String
    val drawerOpenMenu: String
    val defaultWorkspaceName: String
    val chatEmptyHeadline: String
    val quickActionLabels: List<String>
    val quickActionSubtitles: List<String>
    val contextChipShort: String
    val stopGeneration: String
    val generationStoppedMsg: String
    val regenerateAction: String
    val stepReadingContext: String
    val stepThinking: String
    val stepWriting: String
    val approvalCardTitle: String
    val approvalCardSubtitle: String
    val approvalPreparing: String
    val approvalApprove: (Int) -> String
    val approvalDismiss: String
    val speedBadgeFirstToken: (String) -> String
    val onlineShort: String
    val stepBadgeListen: String
    val stepBadgeThink: String
    val stepBadgeAct: String
    val mascotSpacesOrb: String
    // Apps & External Actions (Level 1 + Level 2 Google OAuth)
    val navApps: String
    val appsTitle: String
    val appsGoogleSection: String
    val appsInstantSection: String
    val appsConnected: String
    val appsNotConnected: String
    val appsNativeReady: String
    val appsNativeGoogleNote: String
    val appsConnectGoogle: String
    val appsReadInbox: String
    val appsViewEvents: String
    val appsDraftEmail: String
    val appsNewEvent: String
    val appsSummarizeInChat: String
    val appsInstantNote: String
    val appsActionBtnLabel: String
    val appsSendNow: String
    val appsApproveOpen: String
    val appsEmailSent: String
    val appsEventCreated: String
    val appsCopiedPasteNote: (String) -> String
    val appsPromptTitle: (String) -> String
    val appsPromptHint: String
    val appsGenerateDraft: String
    val appsRecipientLabel: String
    val appsSubjectLabel: String
    val appsBodyLabel: String
    val appsEventTitleLabel: String
    val appsInHoursLabel: (Int) -> String
    val appsNoEmails: String
    val appsNoEvents: String
    val appsActionSheetTitle: String
    val appsGoogleAuthorized: String
    val appsReauthNeeded: String
    // Home, Live Activity, Multi-Agents & Background Autonomy
    val navHome: String
    val navActivity: String
    val navAgents: String
    val speedFast: String
    val speedBalanced: String
    val speedDeep: String
    val homeQuickPromptHint: String
    val homeKpiActive: String
    val homeKpiAgents: String
    val homeKpiTasks: String
    val homeKpiDone: String
    val homeRunningNow: String
    val homeSeeAll: String
    val homeNoActiveMissions: String
    val homeLaunchMissionCta: String
    val homeYourTeam: String
    val homeAddAgent: String
    val homeStudioSection: String
    val homeSpeedLabel: String
    val homeRecentRuns: String
    val activityTitle: String
    val activityBgTitle: String
    val activityBgSubtitle: String
    val activityWatchLabel: String
    val activityWatchActive: String
    val activityWatchHint: String
    val activityNotifGrant: String
    val activityNewMission: String
    val activityFilterAll: String
    val activityFilterRunning: String
    val activityFilterQueued: String
    val activityFilterDone: String
    val activityEmptyTitle: String
    val activityEmptySubtitle: String
    val activityConsoleTitle: String
    val activityResultTitle: String
    val activityRunBg: String
    val activityPause: String
    val activityRetry: String
    val activityProgressLabel: (Int) -> String
    val missionDialogTitle: String
    val missionTitleLabel: String
    val missionPromptLabel: String
    val missionAssignLabel: String
    val missionBgSwitch: String
    val missionLaunchNow: String
    val missionQueued: String
    val missionRunning: String
    val missionCompleted: String
    val missionFailed: String
    val missionPaused: String
    val missionDispatchedMsg: String
    val missionBackgroundBadge: String
    val agentsTitle: String
    val agentsOrchestratorSubtitle: String
    val agentsSpawnAi: String
    val agentsAddManual: String
    val agentsSpawnDialogTitle: String
    val agentsSpawnDialogHint: String
    val agentsSpawnCta: String
    val agentsSpawnedMsg: (Int) -> String
    val agentsEmptyTitle: String
    val agentsEmptySubtitle: String
    val agentNameLabel: String
    val agentRoleTitleLabel: String
    val agentInstructionsLabel: String
    val agentAccentLabel: String
    val agentAssignMission: String
    val agentChatAction: String
    val agentTogglePause: String
    val agentToggleActivate: String
    val agentStatusIdle: String
    val agentStatusWorking: String
    val agentStatusPaused: String
    val agentStatusDone: String
    val agentCompletedRuns: (Int) -> String
    val agentCreateTitle: String
    val agentEditTitle: String
    val roleResearch: String
    val roleCode: String
    val roleWriter: String
    val roleSocial: String
    val rolePlanner: String
    val roleAnalyst: String
    val roleCustom: String
    val spawnFromReplyAction: String
    val mainAgentOption: String
    // Autonomous Self-Spawning & Dev Cloud Apps
    val autoSpawnTitle: String
    val autoSpawnSubtitle: String
    val autoSpawnChip: String
    val autoSpawnBannerTitle: String
    val autoSpawnOpenTeam: String
    val autoSpawnCreatedMsg: (Int, String) -> String
    val appsDevSection: String
    val appsDevSubtitle: String
    val appsConfigureToken: String
    val appsDisconnect: String
    val appsTokenInputLabel: String
    val appsSecondaryGithub: String
    val appsSecondarySupabase: String
    val appsSecondaryVercel: String
    val appsSecondaryCloudflare: String
    val appsSaveConnect: String
    val appsOpenDashboard: String
    val appsDraftWithAi: String
    val appsSyncResources: String
    val appsSendSummaryToChat: String
    val appsBuiltInLabel: String
    val appsSecurityNote: String
    val appsIssueCreated: String
    val appsGithubIssueBtn: String
    val appsRepoSlugLabel: String
    val appsDevConnectHint: String
    val appsDevSyncedMsg: (String) -> String
    val appsDevDisconnectedMsg: (String) -> String
    val appsOpenAndConnect: (String) -> String
    val appsWaitingReturn: String
    val appsTokenDetectedTitle: String
    val appsTokenDetectedBody: String
    val appsConnectNowBtn: String
    val appsManualPasteToggle: String
    val appsOneTapStepHint: (String) -> String
    val appsHubTitle: String
    val appsHubSubtitle: (Int) -> String
    val appsHubAskBotBtn: String
    val appsHubAskBotPrompt: String
    val appsGithubDeviceHint: String
    val appsGithubDeviceCodeCopied: (String) -> String
    val appsGithubDeviceWaiting: String
    // Private & Group Agent Chat
    val chatGroupChannel: String
    val chatGroupSubtitle: String
    val chatGroupMembersCount: (Int) -> String
    val chatGroupEmptyTitle: String
    val chatGroupEmptyNoAgents: String
    val chatPrivateBadge: String
    val chatPrivatePlaceholder: (String) -> String
    val chatGroupPlaceholder: String
    val chatGroupCtaTitle: String
    val chatGroupCtaSubtitle: String
    val chatNewAgentPill: String
    val chatGroupStarterPrompts: List<String>
    // Performance & Spotlight Upgrades
    val homeBriefingTitle: String
    val homeBriefingSubtitle: String
    val homeBriefingGenerate: String
    val globalSearchTitle: String
    val globalSearchHint: String
    val globalSearchCommands: String
    val globalSearchEmpty: String
    val missionDiscussAction: String
    val mentionLabel: String
    // Media Studio & Publishing Extensions
    val navMedia: String
    val mediaTitle: String
    val mediaSubtitle: String
    val mediaTypeImage: String
    val mediaTypeVideo: String
    val mediaPromptLabel: String
    val mediaPromptHint: String
    val mediaReferencePick: String
    val mediaReferenceAttached: String
    val mediaAgentStyleLabel: String
    val mediaGenerateCta: String
    val mediaGeneratingImage: String
    val mediaGeneratingVideo: String
    val mediaEmptyTitle: String
    val mediaEmptySubtitle: String
    val mediaPublishAction: String
    val mediaAttachMediaBtn: String
    val mediaGenerateInlineBtn: String
    val mediaReadyBanner: String
    val mediaOpenStudio: String
    val webhookSection: String
    val webhookSubtitle: String
    val webhookTitle: String
    val webhookUrlLabel: String
    val webhookSecretLabel: String
    val webhookLabelHint: String
    val webhookUrlError: String
    val webhookTestBtn: String
    val webhookSendNow: String
    val webhookSentMsg: (String) -> String
    val webhookSavedMsg: String
    // Buffer Social Publishing
    val bufferTitle: String
    val bufferSubtitle: String
    val bufferTokenLabel: String
    val bufferTokenHint: String
    val bufferSyncBtn: String
    val bufferScheduleBtn: String
    val bufferQueueMode: String
    val bufferNowMode: String
    val bufferOpenAppBtn: String
    val bufferScheduledMsg: (Int) -> String
    val bufferSavedMsg: String
    val bufferChannelsEmpty: String
    // Live Execution Trace, Chronometer & Overnight Multi-Hour Autonomy
    val durationRunningFor: (String, String) -> String
    val durationRanFor: (String, String) -> String
    val thoughtForLabel: (String) -> String
    val executionStepsTitle: String
    val executionChecklistTitle: String
    val missionDurationLabel: String
    val durationModeStandard: String
    val durationModeHours: String
    val durationModeOvernight: String
    val missionHoursChip: (Int) -> String
    val missionCycleBadge: (Int, Int) -> String
    val missionAdvanceCycleBtn: String
    val missionOvernightHint: String
    val missionOvernightStartedMsg: (Int) -> String
    // Settings & About
    val navSettings: String
    val settingsTitle: String
    val settingsGeneralSection: String
    val settingsAgentsSection: String
    val settingsAboutSection: String
    val settingsAppNameLabel: String
    val settingsVersionLabel: String
    val settingsPackageLabel: String
    val settingsCopyrightNotice: String
    val settingsWorkspaceRow: String
    val settingsIntegrationsRow: String
    // Legal & Account Deletion (Play Store compliance)
    val settingsLegalSection: String
    val settingsPrivacyPolicy: String
    val settingsTermsOfService: String
    val settingsDataDeletionPage: String
    val settingsDeleteAccount: String
    val settingsDeleteAccountTitle: String
    val settingsDeleteAccountMessage: String
    val settingsDeleteAccountConfirm: String
    val settingsDeletingAccount: String
    val settingsDeleteAccountSuccess: String
    val settingsDeleteAccountReauth: String
    val settingsDeleteAccountError: String
    // Auth Diagnostics & Studio Copy
    val authStudioByline: String
    val authErrorPlayServices: String
    val authErrorConfigMissing: String
    val authErrorShaMismatch: String
    val authErrorNoAccount: String
    val authErrorNetwork: String
    val authErrorInterrupted: String
    // App Updates
    val updateAvailableTitle: String
    val updateNewVersionLabel: (String) -> String
    val updateCurrentVsLatest: (String, String) -> String
    val updateChoicePrompt: String
    val updateInstallNowBtn: String
    val updateLaterBtn: String
    val updateSkipVersionBtn: String
    val settingsUpdatesSection: String
    val settingsUpdateNotifTitle: String
    val settingsUpdateNotifSubtitle: String
    val settingsCheckUpdateBtn: String
    val settingsCheckingUpdates: String
    val settingsUpToDateMsg: String
    val settingsUpdateRepoNotSet: String
    val settingsUpdateErrorMsg: String
}

fun stringsFor(lang: AppLanguage): LocalizedStrings = when (lang) {
    AppLanguage.FR -> FrenchStrings
    AppLanguage.ES -> SpanishStrings
    AppLanguage.EN -> EnglishStrings
}

private object FrenchStrings : LocalizedStrings {
    override val language: AppLanguage = AppLanguage.FR
    override val authTagline = "Votre duo IA collaboratif"
    override val authSubtitle = "Pensez, codez, planifiez et échangez en temps réel en français, espagnol et anglais."
    override val authFeatureDuet = "Agent Duet"
    override val authFeatureCode = "Code Live"
    override val authFeatureTasks = "Tâches IA"
    override val authFeatureVisio = "Studio Visio"
    override val signInWithGoogle = "Continuer avec Google"
    override val signingIn = "Connexion…"
    override val navDuet = "Chat"
    override val navTasks = "Tâches"
    override val navCode = "Code"
    override val navVisio = "Visio"
    override val save = "Enregistrer"
    override val cancel = "Annuler"
    override val create = "Créer"
    override val delete = "Supprimer"
    override val edit = "Modifier"
    override val close = "Fermer"
    override val copy = "Copier"
    override val copied = "Copié"
    override val share = "Partager"
    override val retry = "Réessayer"
    override val search = "Rechercher…"
    override val all = "Tout"
    override val loading = "Chargement…"
    override val darkMode = "Sombre"
    override val lightMode = "Clair"
    override val accountTitle = "Compte & Préférences"
    override val languageLabel = "Langue"
    override val appearanceLabel = "Thème"
    override val signOut = "Se déconnecter"
    override val projectsTitle = "Espaces"
    override val newProject = "Nouvel espace"
    override val projectNameHint = "Ex. Application Mobile"
    override val projectDescHint = "Objectif ou contexte…"
    override val noProjectsTitle = "Bienvenue sur Nexora Nexi"
    override val noProjectsSubtitle = "Votre espace personnel se prépare pour discuter, coder et organiser vos tâches."
    override val createFirstProject = "Créer mon espace"
    override val deleteProjectConfirm = "Supprimer cet espace ?"
    override val activeWorkspace = "Mon espace"
    override val duetTitle = "Nexora Nexi"
    override val duetSubtitle = "Assistant personnel"
    override val duetPlaceholder = "Écrire un message…"
    override val duetContextOn = "Espace lié"
    override val duetContextOff = "Mode libre"
    override val duetClearChat = "Nouvelle discussion"
    override val duetStarterPrompts = listOf(
        "Conçois l'architecture Kotlin Compose d'un flux temps réel.",
        "Découpe le lancement de ce projet en 4 étapes prioritaires.",
        "Écris un extrait Python pour valider des webhooks sécurisés.",
        "Prépare l'ordre du jour de notre prochaine réunion produit."
    )
    override val saveSnippetToCode = "Enregistrer dans Code"
    override val snippetSaved = "Extrait ajouté à l'onglet Code"
    override val duetWelcomeTitle = "Prêt à collaborer ?"
    override val duetWelcomeBody = "Posez une question technique, partagez une idée ou générez du code et des tâches directement liés à votre projet."
    override val thinkingStatus = "Nexora Nexi réfléchit…"
    override val tasksTitle = "Tableau des tâches"
    override val addTask = "Nouvelle tâche"
    override val generateTasksAi = "Générer IA"
    override val generateTasksTitle = "Planifier avec Nexora Nexi IA"
    override val generateTasksHint = "Décrivez l'objectif à découper en tâches actionnables…"
    override val generateNow = "Générer les tâches"
    override val statusTodo = "À faire"
    override val statusInProgress = "En cours"
    override val statusDone = "Terminé"
    override val priorityLow = "Basse"
    override val priorityMedium = "Moyenne"
    override val priorityHigh = "Haute"
    override val priorityUrgent = "Critique"
    override val taskTitleLabel = "Titre de la tâche"
    override val taskDescLabel = "Détails"
    override val taskAssigneeLabel = "Responsable (optionnel)"
    override val tasksEmptyTitle = "Aucune tâche ici"
    override val tasksEmptySubtitle = "Ajoutez une tâche manuellement ou laissez l'IA découper votre prochain jalon."
    override val progressLabel = "Progression"
    override val tasksGeneratedMsg: (Int) -> String = { count -> "$count tâches créées par l'IA" }
    override val codeTitle = "Hub de Code"
    override val addSnippet = "Nouvel extrait"
    override val snippetTitleLabel = "Nom du fichier / titre"
    override val snippetLanguageLabel = "Langage"
    override val snippetCodeLabel = "Code source"
    override val snippetDescLabel = "Description (optionnel)"
    override val codeEmptyTitle = "Aucun extrait partagé"
    override val codeEmptySubtitle = "Partagez des extraits syntaxés, demandez une revue IA ou enregistrez le code généré depuis Duet."
    override val aiExplain = "Expliquer"
    override val aiOptimize = "Optimiser"
    override val aiReview = "Revue bugs"
    override val aiReviewResultTitle = "Analyse Nexora Nexi IA"
    override val linesLabel: (Int) -> String = { count -> "$count lignes" }
    override val visioTitle = "Studio Visio"
    override val newMeeting = "Nouvelle session"
    override val meetingTitleLabel = "Titre de la réunion"
    override val roomCodeLabel = "Code de salle"
    override val launchExternalRoom = "Rejoindre la salle vidéo"
    override val cameraOn = "Caméra active"
    override val cameraOff = "Caméra coupée"
    override val micOn = "Micro actif"
    override val micMuted = "Micro coupé"
    override val permissionNeededTitle = "Accès caméra et micro"
    override val permissionNeededBody = "Autorisez la caméra pour l'aperçu en direct et le micro pour dicter vos notes de réunion."
    override val grantPermissions = "Autoriser"
    override val meetingNotesLabel = "Notes de réunion"
    override val meetingNotesHint = "Notez les décisions clés, ou dictez avec le micro…"
    override val dictateNote = "Dicter"
    override val listeningStatus = "Écoute en cours…"
    override val summarizeWithAi = "Résumer & Extraire tâches"
    override val aiSummaryTitle = "Synthèse IA"
    override val endMeeting = "Clôturer"
    override val meetingActive = "En cours"
    override val meetingEnded = "Terminée"
    override val visioEmptyTitle = "Prêt pour une session live"
    override val visioEmptySubtitle = "Créez une salle de visioconférence pour prévisualiser votre caméra, inviter votre équipe et résumer vos notes avec l'IA."
    override val shareInvite = "Inviter"
    override val meetingTasksCreatedMsg: (Int) -> String = { count -> "Résumé prêt · $count tâches ajoutées" }
    override val speechUnavailable = "La dictée vocale n'est pas disponible sur cet appareil."
    override val saveNotes = "Sauvegarder notes"
    override val notesSaved = "Notes enregistrées"
    override val inviteTemplate: (String, String, String?) -> String = { title, code, link ->
        val base = "Rejoins la session Nexora Nexi « $title »\nCode de salle : $code"
        if (!link.isNullOrBlank()) "$base\nLien : $link" else base
    }
    override val meetingLinkLabel = "Lien vidéo (Meet, Zoom, Teams…)"
    override val meetingLinkPlaceholder = "https://meet.google.com/..."
    override val invalidLinkError = "Entrez une URL HTTPS valide."
    override val openMeetingLink = "Ouvrir le lien"
    override val openGoogleMeet = "Créer une salle Google Meet"
    override val chooseProviderTitle = "Lien de visioconférence"
    override val roomCodeCopied = "Code de salle copié"
    override val providerHintNote = "Créez une salle Google Meet fiable ou collez votre lien Zoom, Teams ou Meet ci-dessous. Votre studio caméra, dictée et synthèse IA fonctionnent directement ici."
    override val openCustomLinkHint = "Coller un lien HTTPS (Meet, Zoom, Teams…)"
    override val greetingPrefix = "Bonjour"
    override val agentReadyStatus = "Agent prêt · Synchronisé"
    override val agentThinkingStatus = "Analyse du contexte…"
    override val agentStreamingStatus = "Génération en direct…"
    override val modeDuet = "Rapide"
    override val modeCode = "Code"
    override val modePlan = "Plan"
    override val modeBrief = "Brief"
    override val pulseTasks: (Int) -> String = { n -> "$n tâches" }
    override val pulseCode: (Int) -> String = { n -> "$n extraits" }
    override val pulseVisio: (Int) -> String = { n -> "$n sessions" }
    override val extractTasksAction = "Créer des tâches"
    override val askDuetAboutThis = "Demander au chat"
    override val voicePromptTooltip = "Dicter"
    override val capabilityTitles = listOf("Architecture", "Plan de sprint", "Code & Revue", "Brief Visio")
    override val capabilitySubtitles = listOf(
        "Concevoir un flux temps réel",
        "Découper vos priorités",
        "Générer ou auditer un extrait",
        "Structurer la prochaine réunion"
    )
    override val openCodeHub = "Voir dans Code"
    override val openTasksBoard = "Voir les Tâches"
    override val openVisioStudio = "Ouvrir Visio"
    override val duetArtifactBadge = "Code prêt"
    override val drawerNewChat = "Nouvelle discussion"
    override val drawerToolsSection = "OUTILS"
    override val drawerSpacesSection = "ESPACES"
    override val drawerNewSpace = "Nouvel espace"
    override val drawerOpenMenu = "Ouvrir le menu"
    override val defaultWorkspaceName = "Mon espace"
    override val chatEmptyHeadline = "Que voulez-vous faire ?"
    override val quickActionLabels = listOf("Planifier", "Coder", "Résumer", "Explorer")
    override val quickActionSubtitles = listOf(
        "Découper un objectif en tâches",
        "Écrire ou corriger du code",
        "Préparer une réunion",
        "Clarifier une idée rapidement"
    )
    override val contextChipShort = "Espace"
    override val stopGeneration = "Arrêter"
    override val generationStoppedMsg = "Génération arrêtée"
    override val regenerateAction = "Régénérer"
    override val stepReadingContext = "Lecture de l'espace…"
    override val stepThinking = "Réflexion…"
    override val stepWriting = "Rédaction en direct…"
    override val approvalCardTitle = "Validation requise"
    override val approvalCardSubtitle = "Choisissez les tâches à ajouter à votre tableau :"
    override val approvalPreparing = "Préparation des tâches à valider…"
    override val approvalApprove: (Int) -> String = { n -> "Ajouter ($n)" }
    override val approvalDismiss = "Ignorer"
    override val speedBadgeFirstToken: (String) -> String = { s -> "1er jeton : $s" }
    override val onlineShort = "En ligne"
    override val stepBadgeListen = "1. Écoute"
    override val stepBadgeThink = "2. Réfléchit"
    override val stepBadgeAct = "3. Agit"
    override val mascotSpacesOrb = "Espaces"
    override val navApps = "Apps"
    override val appsTitle = "Apps & Actions"
    override val appsGoogleSection = "GMAIL & AGENDA NATIFS"
    override val appsInstantSection = "PARTAGE RAPIDE VALIDÉ"
    override val appsConnected = "Connecté"
    override val appsNotConnected = "Non connecté"
    override val appsNativeReady = "Prêt · Mode natif"
    override val appsNativeGoogleNote = "L'IA prépare votre brouillon puis ouvre Gmail ou Google Agenda sans autorisation sensible ni écran de blocage."
    override val appsConnectGoogle = "Connecter Gmail & Agenda"
    override val appsReadInbox = "Lire les 5 derniers mails"
    override val appsViewEvents = "Voir mon agenda"
    override val appsDraftEmail = "Écrire un mail"
    override val appsNewEvent = "Créer événement"
    override val appsSummarizeInChat = "Résumer dans le chat"
    override val appsInstantNote = "L'agent rédige et vous fait valider avant d'ouvrir WhatsApp, X, Instagram, Facebook ou SMS."
    override val appsActionBtnLabel = "Publier / Envoyer"
    override val appsSendNow = "Envoyer maintenant"
    override val appsApproveOpen = "Approuver & Ouvrir"
    override val appsEmailSent = "Brouillon ouvert dans votre messagerie"
    override val appsEventCreated = "Événement ouvert dans votre agenda"
    override val appsCopiedPasteNote: (String) -> String = { app -> "Texte copié — collez-le dans $app" }
    override val appsPromptTitle: (String) -> String = { app -> "Préparer pour $app" }
    override val appsPromptHint = "Ex. Annonce la sortie de notre nouvelle version avec un ton dynamique…"
    override val appsGenerateDraft = "Rédiger avec l'IA"
    override val appsRecipientLabel = "Destinataire (mail ou numéro)"
    override val appsSubjectLabel = "Objet"
    override val appsBodyLabel = "Message / Post"
    override val appsEventTitleLabel = "Titre de l'événement"
    override val appsInHoursLabel: (Int) -> String = { h -> "Dans ${h}h" }
    override val appsNoEmails = "Aucun e-mail récent trouvé."
    override val appsNoEvents = "Aucun événement à venir."
    override val appsActionSheetTitle = "Envoyer ou publier vers…"
    override val appsGoogleAuthorized = "Gmail et Google Agenda connectés"
    override val appsReauthNeeded = "Reconnectez Google pour actualiser l'accès."
    override val navHome = "Accueil"
    override val navActivity = "Activité"
    override val navAgents = "Agents"
    override val speedFast = "Rapide"
    override val speedBalanced = "Équilibré"
    override val speedDeep = "Profond"
    override val homeQuickPromptHint = "Lancer une idée ou une mission…"
    override val homeKpiActive = "En cours"
    override val homeKpiAgents = "Agents"
    override val homeKpiTasks = "Tâches"
    override val homeKpiDone = "Terminées"
    override val homeRunningNow = "En cours maintenant"
    override val homeSeeAll = "Tout voir"
    override val homeNoActiveMissions = "Aucune mission active pour le moment."
    override val homeLaunchMissionCta = "Lancer une mission"
    override val homeYourTeam = "Votre équipe IA"
    override val homeAddAgent = "+ Agent"
    override val homeStudioSection = "OUTILS DU STUDIO"
    override val homeSpeedLabel = "Vitesse de raisonnement"
    override val homeRecentRuns = "DERNIÈRES EXÉCUTIONS"
    override val activityTitle = "Agent en action"
    override val activityBgTitle = "Travail en arrière-plan"
    override val activityBgSubtitle = "Vos agents continuent même si vous fermez l'app ou verrouillez le téléphone."
    override val activityWatchLabel = "Veille autonome (15 min)"
    override val activityWatchActive = "Active · traite la file automatiquement"
    override val activityWatchHint = "Activez les notifications pour être alerté dès qu'une mission se termine."
    override val activityNotifGrant = "Activer les alertes"
    override val activityNewMission = "Nouvelle mission"
    override val activityFilterAll = "Toutes"
    override val activityFilterRunning = "En cours"
    override val activityFilterQueued = "En file"
    override val activityFilterDone = "Terminées"
    override val activityEmptyTitle = "Aucune mission lancée"
    override val activityEmptySubtitle = "Confiez une tâche à Nexora Nexi ou à un sous-agent pour suivre son exécution en direct et en arrière-plan."
    override val activityConsoleTitle = "Journal d'exécution"
    override val activityResultTitle = "Livrable produit"
    override val activityRunBg = "Exécuter en arrière-plan"
    override val activityPause = "Pause"
    override val activityRetry = "Relancer"
    override val activityProgressLabel: (Int) -> String = { p -> "Progression · $p%" }
    override val missionDialogTitle = "Lancer une mission autonome"
    override val missionTitleLabel = "Titre de la mission"
    override val missionPromptLabel = "Instructions détaillées pour l'agent…"
    override val missionAssignLabel = "Agent assigné"
    override val missionBgSwitch = "Continuer en arrière-plan"
    override val missionLaunchNow = "Lancer la mission"
    override val missionQueued = "En file"
    override val missionRunning = "En cours"
    override val missionCompleted = "Terminée"
    override val missionFailed = "Échec"
    override val missionPaused = "En pause"
    override val missionDispatchedMsg = "Mission lancée — l'agent travaille en arrière-plan"
    override val missionBackgroundBadge = "Arrière-plan"
    override val agentsTitle = "Équipe d'agents"
    override val agentsOrchestratorSubtitle = "Orchestrateur principal · peut créer des sous-agents spécialisés"
    override val agentsSpawnAi = "Auto-créer une équipe"
    override val agentsAddManual = "Nouvel agent"
    override val agentsSpawnDialogTitle = "Créer des agents avec Nexora Nexi"
    override val agentsSpawnDialogHint = "Décrivez votre objectif (ex. Lancer mon app sur X, corriger le code Kotlin et planifier le sprint)…"
    override val agentsSpawnCta = "Générer l'équipe IA"
    override val agentsSpawnedMsg: (Int) -> String = { n -> "$n sous-agents créés et prêts !" }
    override val agentsEmptyTitle = "Aucun sous-agent créé"
    override val agentsEmptySubtitle = "Créez des agents spécialisés (Recherche, Code, Rédaction, Social…) ou laissez Nexora Nexi composer votre équipe."
    override val agentNameLabel = "Nom de l'agent"
    override val agentRoleTitleLabel = "Titre du rôle (ex. Growth X)"
    override val agentInstructionsLabel = "Instructions / spécialité"
    override val agentAccentLabel = "Couleur signature"
    override val agentAssignMission = "Assigner mission"
    override val agentChatAction = "Discuter"
    override val agentTogglePause = "Mettre en pause"
    override val agentToggleActivate = "Activer"
    override val agentStatusIdle = "Prêt"
    override val agentStatusWorking = "Travaille"
    override val agentStatusPaused = "Pause"
    override val agentStatusDone = "Terminé"
    override val agentCompletedRuns: (Int) -> String = { n -> "$n terminées" }
    override val agentCreateTitle = "Créer un sous-agent"
    override val agentEditTitle = "Modifier le sous-agent"
    override val roleResearch = "Recherche"
    override val roleCode = "Code"
    override val roleWriter = "Rédacteur"
    override val roleSocial = "Social"
    override val rolePlanner = "Planificateur"
    override val roleAnalyst = "Analyste"
    override val roleCustom = "Sur mesure"
    override val spawnFromReplyAction = "Créer agents"
    override val mainAgentOption = "Nexora Nexi (Principal)"
    override val autoSpawnTitle = "Création autonome d'agents"
    override val autoSpawnSubtitle = "Nexora Nexi peut créer lui-même des sous-agents et leur attribuer un rôle dès que le projet le demande."
    override val autoSpawnChip = "Auto-agents"
    override val autoSpawnBannerTitle = "Agents créés par Nexora Nexi"
    override val autoSpawnOpenTeam = "Voir l'équipe"
    override val autoSpawnCreatedMsg: (Int, String) -> String = { n, names -> "$n agent(s) créé(s) : $names" }
    override val appsDevSection = "CLOUD & DEVOPS"
    override val appsDevSubtitle = "Connectez vos plateformes dev pour inspecter vos projets, ouvrir des issues GitHub ou générer vos configs."
    override val appsConfigureToken = "Connecter"
    override val appsDisconnect = "Déconnecter"
    override val appsTokenInputLabel = "Jeton d'accès (API / PAT)"
    override val appsSecondaryGithub = "Dépôt par défaut (ex. user/repo)"
    override val appsSecondarySupabase = "URL projet (optionnel : https://xxx.supabase.co)"
    override val appsSecondaryVercel = "Team ID (optionnel)"
    override val appsSecondaryCloudflare = "Note / compte (optionnel)"
    override val appsSaveConnect = "Enregistrer & Synchroniser"
    override val appsOpenDashboard = "Dashboard"
    override val appsDraftWithAi = "Préparer avec IA"
    override val appsSyncResources = "Actualiser"
    override val appsSendSummaryToChat = "Analyser dans le chat"
    override val appsBuiltInLabel = "Intégré"
    override val appsSecurityNote = "Vos jetons restent chiffrés localement sur cet appareil (Android Keystore) et ne sont jamais partagés."
    override val appsIssueCreated = "Issue GitHub créée !"
    override val appsGithubIssueBtn = "Créer Issue GitHub"
    override val appsRepoSlugLabel = "Dépôt GitHub (owner/repo)"
    override val appsDevConnectHint = "Connectez votre compte directement sur le site officiel, puis revenez ici — l'app détecte automatiquement votre accès."
    override val appsDevSyncedMsg: (String) -> String = { app -> "$app synchronisé avec succès" }
    override val appsDevDisconnectedMsg: (String) -> String = { app -> "$app déconnecté" }
    override val appsOpenAndConnect: (String) -> String = { app -> "Ouvrir $app & connecter" }
    override val appsWaitingReturn = "En attente de votre retour depuis le navigateur… Copiez votre clé puis revenez ici."
    override val appsTokenDetectedTitle = "Accès détecté automatiquement"
    override val appsTokenDetectedBody = "Votre clé a été reconnue. Appuyez ci-dessous pour connecter et synchroniser avec le bot."
    override val appsConnectNowBtn = "Connecter maintenant"
    override val appsManualPasteToggle = "Ou coller une clé manuellement"
    override val appsOneTapStepHint: (String) -> String = { app -> "1. Appuyez ci-dessous  ·  2. Connectez-vous sur $app  ·  3. Revenez ici" }
    override val appsHubTitle = "Ce que le bot connaît"
    override val appsHubSubtitle: (Int) -> String = { n -> "$n service(s) actif(s) · synchronisés avec Nexora Nexi" }
    override val appsHubAskBotBtn = "Demander au bot"
    override val appsHubAskBotPrompt = "Liste toutes les applications et plateformes auxquelles tu es connecté actuellement, ce que tu vois dans chacune, et propose les prochaines actions utiles."
    override val appsGithubDeviceHint = "Connexion directe GitHub : saisissez ce code sur la page ouverte pour autoriser l'app sans copier de jeton."
    override val appsGithubDeviceCodeCopied: (String) -> String = { code -> "Code $code copié — collez-le sur GitHub" }
    override val appsGithubDeviceWaiting = "En attente de votre validation sur GitHub…"
    override val chatGroupChannel = "Groupe"
    override val chatGroupSubtitle = "Parlez à toute votre équipe d'agents en direct."
    override val chatGroupMembersCount: (Int) -> String = { n -> "$n agents" }
    override val chatGroupEmptyTitle = "Salon de groupe IA"
    override val chatGroupEmptyNoAgents = "Créez des sous-agents pour des échanges multi-agents, ou lancez la discussion ici."
    override val chatPrivateBadge = "Privé 1-à-1"
    override val chatPrivatePlaceholder: (String) -> String = { name -> "Message privé à $name…" }
    override val chatGroupPlaceholder = "Parler à tout le groupe…"
    override val chatGroupCtaTitle = "Chat de groupe"
    override val chatGroupCtaSubtitle = "Discuter avec tous vos agents ensemble"
    override val chatNewAgentPill = "+ Agent"
    override val chatGroupStarterPrompts = listOf(
        "Faites un point rapide chacun sur nos priorités.",
        "Répartissez-vous le plan de lancement en 3 actions.",
        "Identifiez le risque majeur de mon plan en 1 phrase chacun."
    )
    override val homeBriefingTitle = "Briefing IA instantané"
    override val homeBriefingSubtitle = "Synthèse en 3 points de vos tâches, missions et messages."
    override val homeBriefingGenerate = "Générer pulse"
    override val globalSearchTitle = "Recherche & Commandes"
    override val globalSearchHint = "Agents, missions, tâches, code, visio…"
    override val globalSearchCommands = "ACTIONS RAPIDES"
    override val globalSearchEmpty = "Aucun élément trouvé."
    override val missionDiscussAction = "Discuter"
    override val mentionLabel = "Mentionner"
    override val navMedia = "Studio"
    override val mediaTitle = "Studio Média IA"
    override val mediaSubtitle = "Vos agents génèrent des images et des reels MP4 prêts à publier."
    override val mediaTypeImage = "Image IA"
    override val mediaTypeVideo = "Vidéo Reel MP4"
    override val mediaPromptLabel = "Décrivez l'image ou la vidéo…"
    override val mediaPromptHint = "Ex. Visuel néon futuriste pour lancer notre app mobile"
    override val mediaReferencePick = "Photo réf."
    override val mediaReferenceAttached = "Photo jointe"
    override val mediaAgentStyleLabel = "Créé par l'agent"
    override val mediaGenerateCta = "Générer"
    override val mediaGeneratingImage = "Création de l'image…"
    override val mediaGeneratingVideo = "Création du reel MP4 (3 scènes)…"
    override val mediaEmptyTitle = "Aucune création média"
    override val mediaEmptySubtitle = "Décrivez un visuel ou une vidéo ci-dessus, ou demandez directement à un agent dans le chat."
    override val mediaPublishAction = "Publier"
    override val mediaAttachMediaBtn = "Joindre photo/vidéo"
    override val mediaGenerateInlineBtn = "Créer image IA"
    override val mediaReadyBanner = "Média généré par l'agent"
    override val mediaOpenStudio = "Voir Studio"
    override val webhookSection = "AUTOMATISATION & WEBHOOKS"
    override val webhookSubtitle = "Publiez automatiquement vos posts et médias via n8n, Make ou Zapier."
    override val webhookTitle = "Webhook HTTPS"
    override val webhookUrlLabel = "URL Webhook HTTPS (ex. https://hook.eu2.make.com/...)"
    override val webhookSecretLabel = "Clé secrète / Bearer (optionnel)"
    override val webhookLabelHint = "Nom du scénario (ex. n8n Social)"
    override val webhookUrlError = "Entrez une URL HTTPS publique valide (hors réseau local)."
    override val webhookTestBtn = "Tester"
    override val webhookSendNow = "Envoyer au Webhook"
    override val webhookSentMsg: (String) -> String = { status -> "Webhook exécuté ($status)" }
    override val webhookSavedMsg = "Webhook HTTPS chiffré enregistré"
    override val bufferTitle = "Buffer (Multi-réseaux)"
    override val bufferSubtitle = "Programmez vos posts sur Instagram, X, Facebook et LinkedIn en 1 clic."
    override val bufferTokenLabel = "Clé API Buffer (Bearer)"
    override val bufferTokenHint = "Créez votre clé dans Buffer > Settings > API"
    override val bufferSyncBtn = "Actualiser canaux"
    override val bufferScheduleBtn = "Envoyer à Buffer"
    override val bufferQueueMode = "File d'attente"
    override val bufferNowMode = "Publier maintenant"
    override val bufferOpenAppBtn = "Ouvrir app Buffer"
    override val bufferScheduledMsg: (Int) -> String = { n -> "Programmé dans Buffer ($n canal/canaux)" }
    override val bufferSavedMsg = "Buffer connecté et canaux synchronisés"
    override val bufferChannelsEmpty = "Aucun canal social trouvé sur ce compte Buffer."
    override val durationRunningFor: (String, String) -> String = { agent, time -> "$agent · En cours depuis $time" }
    override val durationRanFor: (String, String) -> String = { agent, time -> "$agent · A pris $time" }
    override val thoughtForLabel: (String) -> String = { time -> "Réflexion pendant $time" }
    override val executionStepsTitle = "Actions en cours"
    override val executionChecklistTitle = "Étapes d'exécution"
    override val missionDurationLabel = "Durée & travail autonome"
    override val durationModeStandard = "Rapide"
    override val durationModeHours = "Plusieurs heures"
    override val durationModeOvernight = "Toute la nuit"
    override val missionHoursChip: (Int) -> String = { h -> "${h}h" }
    override val missionCycleBadge: (Int, Int) -> String = { c, t -> "Cycle $c/$t" }
    override val missionAdvanceCycleBtn = "Cycle suivant"
    override val missionOvernightHint = "L'agent enchaîne des cycles de recherche et de rédaction en arrière-plan même téléphone verrouillé ou fermé."
    override val missionOvernightStartedMsg: (Int) -> String = { h -> "Mission autonome lancée (${h}h en arrière-plan)" }
    override val navSettings = "Paramètres"
    override val settingsTitle = "Paramètres"
    override val settingsGeneralSection = "APPARENCE & LANGUE"
    override val settingsAgentsSection = "AGENTS & AUTONOMIE"
    override val settingsAboutSection = "À PROPOS DE L'APPLICATION"
    override val settingsAppNameLabel = "Nom de l'application"
    override val settingsVersionLabel = "Version"
    override val settingsPackageLabel = "Identifiant du package"
    override val settingsCopyrightNotice = "© 2026–2027 Aither Group · Nexora Nexi. Tous droits réservés."
    override val settingsWorkspaceRow = "Espace actif"
    override val settingsIntegrationsRow = "Connecteurs & Buffer"
    override val settingsLegalSection = "CONFIDENTIALITÉ & MENTIONS LÉGALES"
    override val settingsPrivacyPolicy = "Politique de confidentialité"
    override val settingsTermsOfService = "Conditions d'utilisation"
    override val settingsDataDeletionPage = "Page de suppression des données"
    override val settingsDeleteAccount = "Supprimer mon compte"
    override val settingsDeleteAccountTitle = "Supprimer définitivement le compte ?"
    override val settingsDeleteAccountMessage = "Cette action effacera votre compte, tous vos espaces, tâches, codes, discussions IA, sous-agents, missions et jetons locaux. Elle est irréversible."
    override val settingsDeleteAccountConfirm = "Supprimer définitivement"
    override val settingsDeletingAccount = "Suppression…"
    override val settingsDeleteAccountSuccess = "Compte et données supprimés."
    override val settingsDeleteAccountReauth = "Par sécurité, déconnectez-vous puis reconnectez-vous avant de supprimer votre compte."
    override val settingsDeleteAccountError = "Impossible de supprimer le compte pour le moment. Réessayez."
    override val authStudioByline = "Aither Group · Suite IA Autonome"
    override val authErrorPlayServices = "Les services Google Play requis ne sont pas à jour sur cet appareil."
    override val authErrorConfigMissing = "La configuration d'authentification Google est momentanément indisponible."
    override val authErrorShaMismatch = "La vérification Google a été refusée après la sélection du compte. Réessayez dans un instant."
    override val authErrorNoAccount = "Aucun compte Google disponible sur cet appareil."
    override val authErrorNetwork = "Connexion réseau impossible avec Google. Vérifiez votre accès Internet et réessayez."
    override val authErrorInterrupted = "La connexion Google a été interrompue après la sélection du compte. Veuillez réessayer."
    override val updateAvailableTitle = "Mise à jour disponible"
    override val updateNewVersionLabel: (String) -> String = { v -> "Nexora Nexi $v est prête" }
    override val updateCurrentVsLatest: (String, String) -> String = { curr, next -> "Installée : v$curr  →  Nouvelle : $next" }
    override val updateChoicePrompt = "Souhaitez-vous installer la nouvelle version maintenant, ou conserver votre version actuelle ?"
    override val updateInstallNowBtn = "Installer"
    override val updateLaterBtn = "Plus tard"
    override val updateSkipVersionBtn = "Ignorer cette version"
    override val settingsUpdatesSection = "MISES À JOUR"
    override val settingsUpdateNotifTitle = "Notifications de mise à jour"
    override val settingsUpdateNotifSubtitle = "Vous alerte dès qu'une nouvelle version est publiée pour choisir de l'installer."
    override val settingsCheckUpdateBtn = "Vérifier les mises à jour"
    override val settingsCheckingUpdates = "Vérification…"
    override val settingsUpToDateMsg = "Votre application est à jour."
    override val settingsUpdateRepoNotSet = "Dépôt GitHub des releases (owner/repo)"
    override val settingsUpdateErrorMsg = "Impossible de vérifier les mises à jour pour le moment."
}

private object SpanishStrings : LocalizedStrings {
    override val language: AppLanguage = AppLanguage.ES
    override val authTagline = "Tu dúo IA colaborativo"
    override val authSubtitle = "Piensa, programa, planifica y colabora en tiempo real en francés, español e inglés."
    override val authFeatureDuet = "Agente Duet"
    override val authFeatureCode = "Código Vivo"
    override val authFeatureTasks = "Tareas IA"
    override val authFeatureVisio = "Estudio Video"
    override val signInWithGoogle = "Continuar con Google"
    override val signingIn = "Conectando…"
    override val navDuet = "Chat"
    override val navTasks = "Tareas"
    override val navCode = "Código"
    override val navVisio = "Video"
    override val save = "Guardar"
    override val cancel = "Cancelar"
    override val create = "Crear"
    override val delete = "Eliminar"
    override val edit = "Editar"
    override val close = "Cerrar"
    override val copy = "Copiar"
    override val copied = "Copiado"
    override val share = "Compartir"
    override val retry = "Reintentar"
    override val search = "Buscar…"
    override val all = "Todo"
    override val loading = "Cargando…"
    override val darkMode = "Oscuro"
    override val lightMode = "Claro"
    override val accountTitle = "Cuenta y Preferencias"
    override val languageLabel = "Idioma"
    override val appearanceLabel = "Tema"
    override val signOut = "Cerrar sesión"
    override val projectsTitle = "Espacios"
    override val newProject = "Nuevo espacio"
    override val projectNameHint = "Ej. App Móvil"
    override val projectDescHint = "Objetivo o contexto…"
    override val noProjectsTitle = "Bienvenido a Nexora Nexi"
    override val noProjectsSubtitle = "Tu espacio personal se está preparando para chatear, programar y organizar tareas."
    override val createFirstProject = "Crear mi espacio"
    override val deleteProjectConfirm = "¿Eliminar este espacio?"
    override val activeWorkspace = "Mi espacio"
    override val duetTitle = "Nexora Nexi"
    override val duetSubtitle = "Asistente personal"
    override val duetPlaceholder = "Escribe un mensaje…"
    override val duetContextOn = "Espacio vinculado"
    override val duetContextOff = "Modo libre"
    override val duetClearChat = "Nuevo chat"
    override val duetStarterPrompts = listOf(
        "Diseña una arquitectura Kotlin Compose en tiempo real.",
        "Divide el lanzamiento de este proyecto en 4 tareas clave.",
        "Escribe un snippet en Python para validar webhooks seguros.",
        "Prepara la agenda de nuestra próxima reunión de producto."
    )
    override val saveSnippetToCode = "Guardar en Código"
    override val snippetSaved = "Fragmento añadido a Código"
    override val duetWelcomeTitle = "¿Listo para colaborar?"
    override val duetWelcomeBody = "Haz una pregunta técnica, explora ideas o genera código y tareas conectadas a tu proyecto."
    override val thinkingStatus = "Nexora Nexi está pensando…"
    override val tasksTitle = "Tablero de tareas"
    override val addTask = "Nueva tarea"
    override val generateTasksAi = "Generar IA"
    override val generateTasksTitle = "Planificar con Nexora Nexi IA"
    override val generateTasksHint = "Describe el objetivo para dividirlo en tareas accionables…"
    override val generateNow = "Generar tareas"
    override val statusTodo = "Por hacer"
    override val statusInProgress = "En curso"
    override val statusDone = "Hecho"
    override val priorityLow = "Baja"
    override val priorityMedium = "Media"
    override val priorityHigh = "Alta"
    override val priorityUrgent = "Crítica"
    override val taskTitleLabel = "Título de la tarea"
    override val taskDescLabel = "Detalles"
    override val taskAssigneeLabel = "Responsable (opcional)"
    override val tasksEmptyTitle = "Sin tareas aún"
    override val tasksEmptySubtitle = "Añade una tarea manualmente o deja que la IA divida tu próximo hito."
    override val progressLabel = "Progreso"
    override val tasksGeneratedMsg: (Int) -> String = { count -> "$count tareas creadas por IA" }
    override val codeTitle = "Hub de Código"
    override val addSnippet = "Nuevo snippet"
    override val snippetTitleLabel = "Nombre de archivo / título"
    override val snippetLanguageLabel = "Lenguaje"
    override val snippetCodeLabel = "Código fuente"
    override val snippetDescLabel = "Descripción (opcional)"
    override val codeEmptyTitle = "Sin código compartido"
    override val codeEmptySubtitle = "Comparte fragmentos, solicita revisión IA o guarda código generado desde Duet."
    override val aiExplain = "Explicar"
    override val aiOptimize = "Optimizar"
    override val aiReview = "Revisar bugs"
    override val aiReviewResultTitle = "Análisis Nexora Nexi IA"
    override val linesLabel: (Int) -> String = { count -> "$count líneas" }
    override val visioTitle = "Estudio de Video"
    override val newMeeting = "Nueva sesión"
    override val meetingTitleLabel = "Título de la reunión"
    override val roomCodeLabel = "Código de sala"
    override val launchExternalRoom = "Abrir sala de video"
    override val cameraOn = "Cámara activa"
    override val cameraOff = "Cámara apagada"
    override val micOn = "Micrófono activo"
    override val micMuted = "Silenciado"
    override val permissionNeededTitle = "Permisos de cámara y micro"
    override val permissionNeededBody = "Permite la cámara para la vista previa en vivo y el micrófono para dictar notas."
    override val grantPermissions = "Autorizar"
    override val meetingNotesLabel = "Notas de la reunión"
    override val meetingNotesHint = "Anota decisiones clave o dicta por voz…"
    override val dictateNote = "Dictar"
    override val listeningStatus = "Escuchando…"
    override val summarizeWithAi = "Resumir y Crear tareas"
    override val aiSummaryTitle = "Resumen IA"
    override val endMeeting = "Finalizar"
    override val meetingActive = "Activa"
    override val meetingEnded = "Finalizada"
    override val visioEmptyTitle = "Listo para una sesión en vivo"
    override val visioEmptySubtitle = "Crea una sala de videoconferencia para probar tu cámara, invitar al equipo y resumir notas con IA."
    override val shareInvite = "Invitar"
    override val meetingTasksCreatedMsg: (Int) -> String = { count -> "Resumen listo · $count tareas añadidas" }
    override val speechUnavailable = "El dictado por voz no está disponible en este dispositivo."
    override val saveNotes = "Guardar notas"
    override val notesSaved = "Notas guardadas"
    override val inviteTemplate: (String, String, String?) -> String = { title, code, link ->
        val base = "Únete a la sesión Nexora Nexi « $title »\nCódigo de sala: $code"
        if (!link.isNullOrBlank()) "$base\nEnlace: $link" else base
    }
    override val meetingLinkLabel = "Enlace de video (Meet, Zoom, Teams…)"
    override val meetingLinkPlaceholder = "https://meet.google.com/..."
    override val invalidLinkError = "Introduce una URL HTTPS válida."
    override val openMeetingLink = "Abrir enlace"
    override val openGoogleMeet = "Crear sala en Google Meet"
    override val chooseProviderTitle = "Enlace de videollamada"
    override val roomCodeCopied = "Código de sala copiado"
    override val providerHintNote = "Crea una sala fiable en Google Meet o pega tu enlace de Zoom, Teams o Meet. Tu cámara, dictado y resumen IA funcionan directamente aquí."
    override val openCustomLinkHint = "Pega un enlace HTTPS (Meet, Zoom, Teams…)"
    override val greetingPrefix = "Hola"
    override val agentReadyStatus = "Agente listo · Sincronizado"
    override val agentThinkingStatus = "Analizando contexto…"
    override val agentStreamingStatus = "Generando en vivo…"
    override val modeDuet = "Rápido"
    override val modeCode = "Código"
    override val modePlan = "Plan"
    override val modeBrief = "Brief"
    override val pulseTasks: (Int) -> String = { n -> "$n tareas" }
    override val pulseCode: (Int) -> String = { n -> "$n snippets" }
    override val pulseVisio: (Int) -> String = { n -> "$n sesiones" }
    override val extractTasksAction = "Crear tareas"
    override val askDuetAboutThis = "Preguntar al chat"
    override val voicePromptTooltip = "Dictar"
    override val capabilityTitles = listOf("Arquitectura", "Plan de sprint", "Código y Revisión", "Brief de Video")
    override val capabilitySubtitles = listOf(
        "Diseñar flujo en tiempo real",
        "Dividir prioridades clave",
        "Generar o auditar un snippet",
        "Preparar la próxima reunión"
    )
    override val openCodeHub = "Ver en Código"
    override val openTasksBoard = "Ver Tareas"
    override val openVisioStudio = "Abrir Video"
    override val duetArtifactBadge = "Código listo"
    override val drawerNewChat = "Nuevo chat"
    override val drawerToolsSection = "HERRAMIENTAS"
    override val drawerSpacesSection = "ESPACIOS"
    override val drawerNewSpace = "Nuevo espacio"
    override val drawerOpenMenu = "Abrir menú"
    override val defaultWorkspaceName = "Mi espacio"
    override val chatEmptyHeadline = "¿Qué quieres hacer?"
    override val quickActionLabels = listOf("Planificar", "Programar", "Resumir", "Explorar")
    override val quickActionSubtitles = listOf(
        "Dividir una meta en tareas",
        "Escribir o corregir código",
        "Preparar una reunión",
        "Aclarar una idea rápido"
    )
    override val contextChipShort = "Espacio"
    override val stopGeneration = "Detener"
    override val generationStoppedMsg = "Generación detenida"
    override val regenerateAction = "Regenerar"
    override val stepReadingContext = "Leyendo el espacio…"
    override val stepThinking = "Pensando…"
    override val stepWriting = "Escribiendo en vivo…"
    override val approvalCardTitle = "Aprobación requerida"
    override val approvalCardSubtitle = "Elige las tareas que quieres añadir:"
    override val approvalPreparing = "Preparando tareas para aprobar…"
    override val approvalApprove: (Int) -> String = { n -> "Añadir ($n)" }
    override val approvalDismiss = "Ignorar"
    override val speedBadgeFirstToken: (String) -> String = { s -> "1er token: $s" }
    override val onlineShort = "En línea"
    override val stepBadgeListen = "1. Escucha"
    override val stepBadgeThink = "2. Piensa"
    override val stepBadgeAct = "3. Actúa"
    override val mascotSpacesOrb = "Espacios"
    override val navApps = "Apps"
    override val appsTitle = "Apps y Acciones"
    override val appsGoogleSection = "GMAIL Y AGENDA NATIVOS"
    override val appsInstantSection = "COMPARTIR RÁPIDO VALIDADO"
    override val appsConnected = "Conectado"
    override val appsNotConnected = "Sin conectar"
    override val appsNativeReady = "Listo · Modo nativo"
    override val appsNativeGoogleNote = "La IA prepara tu borrador y abre Gmail o Google Calendar sin permisos sensibles ni pantallas de bloqueo."
    override val appsConnectGoogle = "Conectar Gmail y Agenda"
    override val appsReadInbox = "Leer últimos 5 correos"
    override val appsViewEvents = "Ver mi agenda"
    override val appsDraftEmail = "Escribir correo"
    override val appsNewEvent = "Crear evento"
    override val appsSummarizeInChat = "Resumir en el chat"
    override val appsInstantNote = "El agente redacta y pide tu aprobación antes de abrir WhatsApp, X, Instagram, Facebook o SMS."
    override val appsActionBtnLabel = "Publicar / Enviar"
    override val appsSendNow = "Enviar ahora"
    override val appsApproveOpen = "Aprobar y Abrir"
    override val appsEmailSent = "Borrador abierto en tu correo"
    override val appsEventCreated = "Evento abierto en tu agenda"
    override val appsCopiedPasteNote: (String) -> String = { app -> "Texto copiado — pégalo en $app" }
    override val appsPromptTitle: (String) -> String = { app -> "Preparar para $app" }
    override val appsPromptHint = "Ej. Anuncia el lanzamiento de nuestra app con un tono cercano…"
    override val appsGenerateDraft = "Redactar con IA"
    override val appsRecipientLabel = "Destinatario (correo o teléfono)"
    override val appsSubjectLabel = "Asunto"
    override val appsBodyLabel = "Mensaje / Post"
    override val appsEventTitleLabel = "Título del evento"
    override val appsInHoursLabel: (Int) -> String = { h -> "En ${h}h" }
    override val appsNoEmails = "No hay correos recientes."
    override val appsNoEvents = "No hay eventos próximos."
    override val appsActionSheetTitle = "Enviar o publicar en…"
    override val appsGoogleAuthorized = "Gmail y Google Calendar conectados"
    override val appsReauthNeeded = "Vuelve a conectar Google para renovar el acceso."
    override val navHome = "Inicio"
    override val navActivity = "Actividad"
    override val navAgents = "Agentes"
    override val speedFast = "Rápido"
    override val speedBalanced = "Equilibrado"
    override val speedDeep = "Profundo"
    override val homeQuickPromptHint = "Lanzar una idea o misión…"
    override val homeKpiActive = "Activas"
    override val homeKpiAgents = "Agentes"
    override val homeKpiTasks = "Tareas"
    override val homeKpiDone = "Listas"
    override val homeRunningNow = "En curso ahora"
    override val homeSeeAll = "Ver todo"
    override val homeNoActiveMissions = "No hay misiones activas todavía."
    override val homeLaunchMissionCta = "Lanzar misión"
    override val homeYourTeam = "Tu equipo IA"
    override val homeAddAgent = "+ Agente"
    override val homeStudioSection = "HERRAMIENTAS"
    override val homeSpeedLabel = "Velocidad de razonamiento"
    override val homeRecentRuns = "EJECUCIONES RECIENTES"
    override val activityTitle = "Agente en acción"
    override val activityBgTitle = "Trabajo en segundo plano"
    override val activityBgSubtitle = "Tus agentes siguen trabajando aunque cierres la app o bloquees el teléfono."
    override val activityWatchLabel = "Vigilancia autónoma (15 min)"
    override val activityWatchActive = "Activa · procesa la cola automáticamente"
    override val activityWatchHint = "Activa las notificaciones para recibir avisos al terminar una misión."
    override val activityNotifGrant = "Activar alertas"
    override val activityNewMission = "Nueva misión"
    override val activityFilterAll = "Todas"
    override val activityFilterRunning = "Activas"
    override val activityFilterQueued = "En cola"
    override val activityFilterDone = "Listas"
    override val activityEmptyTitle = "Sin misiones aún"
    override val activityEmptySubtitle = "Asigna una tarea a Nexora Nexi o a un subagente para seguirla en vivo y en segundo plano."
    override val activityConsoleTitle = "Registro en vivo"
    override val activityResultTitle = "Resultado generado"
    override val activityRunBg = "Ejecutar en segundo plano"
    override val activityPause = "Pausar"
    override val activityRetry = "Reintentar"
    override val activityProgressLabel: (Int) -> String = { p -> "Progreso · $p%" }
    override val missionDialogTitle = "Lanzar misión autónoma"
    override val missionTitleLabel = "Título de la misión"
    override val missionPromptLabel = "Instrucciones detalladas para el agente…"
    override val missionAssignLabel = "Agente asignado"
    override val missionBgSwitch = "Continuar en segundo plano"
    override val missionLaunchNow = "Lanzar misión"
    override val missionQueued = "En cola"
    override val missionRunning = "En curso"
    override val missionCompleted = "Completada"
    override val missionFailed = "Error"
    override val missionPaused = "En pausa"
    override val missionDispatchedMsg = "Misión iniciada en segundo plano"
    override val missionBackgroundBadge = "Segundo plano"
    override val agentsTitle = "Equipo de agentes"
    override val agentsOrchestratorSubtitle = "Orquestador principal · puede crear subagentes especializados"
    override val agentsSpawnAi = "Auto-crear equipo"
    override val agentsAddManual = "Nuevo agente"
    override val agentsSpawnDialogTitle = "Crear agentes con Nexora Nexi"
    override val agentsSpawnDialogHint = "Describe tu objetivo (ej. Lanzar mi app, mejorar Kotlin y planificar sprint)…"
    override val agentsSpawnCta = "Generar equipo IA"
    override val agentsSpawnedMsg: (Int) -> String = { n -> "¡$n subagentes creados y listos!" }
    override val agentsEmptyTitle = "Sin subagentes todavía"
    override val agentsEmptySubtitle = "Crea agentes especializados o deja que Nexora Nexi organice tu equipo automáticamente."
    override val agentNameLabel = "Nombre del agente"
    override val agentRoleTitleLabel = "Rol (ej. Growth X)"
    override val agentInstructionsLabel = "Instrucciones / especialidad"
    override val agentAccentLabel = "Color"
    override val agentAssignMission = "Asignar misión"
    override val agentChatAction = "Chatear"
    override val agentTogglePause = "Pausar"
    override val agentToggleActivate = "Activar"
    override val agentStatusIdle = "Listo"
    override val agentStatusWorking = "Trabajando"
    override val agentStatusPaused = "Pausa"
    override val agentStatusDone = "Listo"
    override val agentCompletedRuns: (Int) -> String = { n -> "$n completadas" }
    override val agentCreateTitle = "Crear subagente"
    override val agentEditTitle = "Editar subagente"
    override val roleResearch = "Investigación"
    override val roleCode = "Código"
    override val roleWriter = "Redactor"
    override val roleSocial = "Social"
    override val rolePlanner = "Planificador"
    override val roleAnalyst = "Analista"
    override val roleCustom = "A medida"
    override val spawnFromReplyAction = "Crear agentes"
    override val mainAgentOption = "Nexora Nexi (Principal)"
    override val autoSpawnTitle = "Creación autónoma de agentes"
    override val autoSpawnSubtitle = "Nexora Nexi puede crear subagentes por sí mismo y asignarles roles cuando la tarea lo requiera."
    override val autoSpawnChip = "Auto-agentes"
    override val autoSpawnBannerTitle = "Agentes creados por Nexora Nexi"
    override val autoSpawnOpenTeam = "Ver equipo"
    override val autoSpawnCreatedMsg: (Int, String) -> String = { n, names -> "$n agente(s) creado(s): $names" }
    override val appsDevSection = "CLOUD Y DEVOPS"
    override val appsDevSubtitle = "Conecta tus plataformas dev para inspeccionar proyectos, crear issues en GitHub o generar configuraciones."
    override val appsConfigureToken = "Conectar"
    override val appsDisconnect = "Desconectar"
    override val appsTokenInputLabel = "Token de acceso (API / PAT)"
    override val appsSecondaryGithub = "Repositorio por defecto (ej. user/repo)"
    override val appsSecondarySupabase = "URL del proyecto (opcional: https://xxx.supabase.co)"
    override val appsSecondaryVercel = "Team ID (opcional)"
    override val appsSecondaryCloudflare = "Nota / cuenta (opcional)"
    override val appsSaveConnect = "Guardar y Sincronizar"
    override val appsOpenDashboard = "Panel"
    override val appsDraftWithAi = "Preparar con IA"
    override val appsSyncResources = "Actualizar"
    override val appsSendSummaryToChat = "Analizar en el chat"
    override val appsBuiltInLabel = "Integrado"
    override val appsSecurityNote = "Tus tokens se cifran localmente en este dispositivo (Android Keystore) y nunca se comparten."
    override val appsIssueCreated = "¡Issue de GitHub creado!"
    override val appsGithubIssueBtn = "Crear Issue GitHub"
    override val appsRepoSlugLabel = "Repositorio GitHub (owner/repo)"
    override val appsDevConnectHint = "Conecta tu cuenta directamente en el sitio oficial y vuelve aquí: la app detecta automáticamente tu acceso."
    override val appsDevSyncedMsg: (String) -> String = { app -> "$app sincronizado correctamente" }
    override val appsDevDisconnectedMsg: (String) -> String = { app -> "$app desconectado" }
    override val appsOpenAndConnect: (String) -> String = { app -> "Abrir $app y conectar" }
    override val appsWaitingReturn = "Esperando tu regreso del navegador… Copia tu clave y vuelve aquí."
    override val appsTokenDetectedTitle = "Acceso detectado automáticamente"
    override val appsTokenDetectedBody = "Tu clave fue reconocida. Pulsa abajo para conectar y sincronizar con el bot."
    override val appsConnectNowBtn = "Conectar ahora"
    override val appsManualPasteToggle = "O pegar una clave manualmente"
    override val appsOneTapStepHint: (String) -> String = { app -> "1. Pulsa abajo  ·  2. Inicia sesión en $app  ·  3. Vuelve aquí" }
    override val appsHubTitle = "Lo que el bot conoce"
    override val appsHubSubtitle: (Int) -> String = { n -> "$n servicio(s) activo(s) · sincronizados con Nexora Nexi" }
    override val appsHubAskBotBtn = "Preguntar al bot"
    override val appsHubAskBotPrompt = "Enumera todas las aplicaciones y plataformas a las que estás conectado ahora, lo que ves en cada una y sugiere los próximos pasos útiles."
    override val appsGithubDeviceHint = "Conexión directa con GitHub: introduce este código en la página abierta para autorizar la app sin copiar tokens."
    override val appsGithubDeviceCodeCopied: (String) -> String = { code -> "Código $code copiado — pégalo en GitHub" }
    override val appsGithubDeviceWaiting = "Esperando tu confirmación en GitHub…"
    override val chatGroupChannel = "Grupo"
    override val chatGroupSubtitle = "Habla con todo tu equipo de agentes en vivo."
    override val chatGroupMembersCount: (Int) -> String = { n -> "$n agentes" }
    override val chatGroupEmptyTitle = "Sala grupal IA"
    override val chatGroupEmptyNoAgents = "Crea subagentes para respuestas en equipo o escribe aquí."
    override val chatPrivateBadge = "Privado 1 a 1"
    override val chatPrivatePlaceholder: (String) -> String = { name -> "Mensaje privado a $name…" }
    override val chatGroupPlaceholder = "Hablar con todo el grupo…"
    override val chatGroupCtaTitle = "Chat grupal"
    override val chatGroupCtaSubtitle = "Habla con todos tus agentes juntos"
    override val chatNewAgentPill = "+ Agente"
    override val chatGroupStarterPrompts = listOf(
        "Den un resumen rápido de prioridades cada uno.",
        "Dividan el lanzamiento en 3 acciones clave.",
        "Identifiquen el mayor riesgo de mi plan en 1 frase cada uno."
    )
    override val homeBriefingTitle = "Resumen IA instantáneo"
    override val homeBriefingSubtitle = "Pulso en 3 puntos de tus tareas, misiones y mensajes."
    override val homeBriefingGenerate = "Generar pulso"
    override val globalSearchTitle = "Búsqueda y Comandos"
    override val globalSearchHint = "Agentes, misiones, tareas, código, video…"
    override val globalSearchCommands = "ACCIONES RÁPIDAS"
    override val globalSearchEmpty = "No se encontraron elementos."
    override val missionDiscussAction = "Chatear"
    override val mentionLabel = "Mencionar"
    override val navMedia = "Estudio"
    override val mediaTitle = "Estudio Media IA"
    override val mediaSubtitle = "Tus agentes crean imágenes y reels MP4 listos para publicar."
    override val mediaTypeImage = "Imagen IA"
    override val mediaTypeVideo = "Video Reel MP4"
    override val mediaPromptLabel = "Describe la imagen o el video…"
    override val mediaPromptHint = "Ej. Visual neón futurista para lanzar nuestra app"
    override val mediaReferencePick = "Foto ref."
    override val mediaReferenceAttached = "Foto adjunta"
    override val mediaAgentStyleLabel = "Creado por agente"
    override val mediaGenerateCta = "Generar"
    override val mediaGeneratingImage = "Creando imagen…"
    override val mediaGeneratingVideo = "Creando reel MP4 (3 escenas)…"
    override val mediaEmptyTitle = "Sin creaciones aún"
    override val mediaEmptySubtitle = "Describe una imagen o video arriba, o pídelo directo a cualquier agente en el chat."
    override val mediaPublishAction = "Publicar"
    override val mediaAttachMediaBtn = "Adjuntar foto/video"
    override val mediaGenerateInlineBtn = "Crear imagen IA"
    override val mediaReadyBanner = "Media generado por el agente"
    override val mediaOpenStudio = "Ver Estudio"
    override val webhookSection = "AUTOMATIZACIÓN Y WEBHOOKS"
    override val webhookSubtitle = "Publica automáticamente textos y medios vía n8n, Make o Zapier."
    override val webhookTitle = "Webhook HTTPS"
    override val webhookUrlLabel = "URL Webhook HTTPS (ej. https://hook.eu2.make.com/...)"
    override val webhookSecretLabel = "Clave secreta / Bearer (opcional)"
    override val webhookLabelHint = "Nombre del flujo (ej. n8n Social)"
    override val webhookUrlError = "Introduce una URL HTTPS pública válida."
    override val webhookTestBtn = "Probar"
    override val webhookSendNow = "Enviar al Webhook"
    override val webhookSentMsg: (String) -> String = { status -> "Webhook enviado ($status)" }
    override val webhookSavedMsg = "Webhook HTTPS cifrado guardado"
    override val bufferTitle = "Buffer (Multi-red)"
    override val bufferSubtitle = "Programa tus posts en Instagram, X, Facebook y LinkedIn en 1 clic."
    override val bufferTokenLabel = "Clave API Buffer (Bearer)"
    override val bufferTokenHint = "Genera tu clave en Buffer > Settings > API"
    override val bufferSyncBtn = "Actualizar canales"
    override val bufferScheduleBtn = "Enviar a Buffer"
    override val bufferQueueMode = "En cola"
    override val bufferNowMode = "Publicar ahora"
    override val bufferOpenAppBtn = "Abrir app Buffer"
    override val bufferScheduledMsg: (Int) -> String = { n -> "Programado en Buffer ($n canal/es)" }
    override val bufferSavedMsg = "Buffer conectado y canales sincronizados"
    override val bufferChannelsEmpty = "No se encontraron canales sociales en Buffer."
    override val durationRunningFor: (String, String) -> String = { agent, time -> "$agent · Ejecutándose $time" }
    override val durationRanFor: (String, String) -> String = { agent, time -> "$agent · Tardó $time" }
    override val thoughtForLabel: (String) -> String = { time -> "Pensó durante $time" }
    override val executionStepsTitle = "Actividad en vivo"
    override val executionChecklistTitle = "Lista de pasos"
    override val missionDurationLabel = "Duración y autonomía"
    override val durationModeStandard = "Rápida"
    override val durationModeHours = "Varias horas"
    override val durationModeOvernight = "Toda la noche"
    override val missionHoursChip: (Int) -> String = { h -> "${h}h" }
    override val missionCycleBadge: (Int, Int) -> String = { c, t -> "Ciclo $c/$t" }
    override val missionAdvanceCycleBtn = "Siguiente ciclo"
    override val missionOvernightHint = "El agente encadena ciclos de investigación y síntesis en segundo plano incluso con el teléfono bloqueado."
    override val missionOvernightStartedMsg: (Int) -> String = { h -> "Misión autónoma iniciada (${h}h en segundo plano)" }
    override val navSettings = "Ajustes"
    override val settingsTitle = "Ajustes"
    override val settingsGeneralSection = "APARIENCIA E IDIOMA"
    override val settingsAgentsSection = "AGENTES Y AUTONOMÍA"
    override val settingsAboutSection = "ACERCA DE LA APLICACIÓN"
    override val settingsAppNameLabel = "Nombre de la app"
    override val settingsVersionLabel = "Versión"
    override val settingsPackageLabel = "Nombre del paquete"
    override val settingsCopyrightNotice = "© 2026–2027 Aither Group · Nexora Nexi. Todos los derechos reservados."
    override val settingsWorkspaceRow = "Espacio activo"
    override val settingsIntegrationsRow = "Conectores y Buffer"
    override val settingsLegalSection = "PRIVACIDAD Y LEGAL"
    override val settingsPrivacyPolicy = "Política de privacidad"
    override val settingsTermsOfService = "Términos de servicio"
    override val settingsDataDeletionPage = "Página de eliminación de datos"
    override val settingsDeleteAccount = "Eliminar mi cuenta"
    override val settingsDeleteAccountTitle = "¿Eliminar definitivamente la cuenta?"
    override val settingsDeleteAccountMessage = "Esta acción borrará tu cuenta, espacios, tareas, código, chats IA, subagentes, misiones y tokens locales. Es irreversible."
    override val settingsDeleteAccountConfirm = "Eliminar definitivamente"
    override val settingsDeletingAccount = "Eliminando…"
    override val settingsDeleteAccountSuccess = "Cuenta y datos eliminados."
    override val settingsDeleteAccountReauth = "Por seguridad, cierra sesión y vuelve a iniciar sesión antes de eliminar tu cuenta."
    override val settingsDeleteAccountError = "No se pudo eliminar la cuenta ahora. Inténtalo de nuevo."
    override val authStudioByline = "Aither Group · Suite IA Autónoma"
    override val authErrorPlayServices = "Se requieren Servicios de Google Play actualizados en este dispositivo."
    override val authErrorConfigMissing = "La configuración de inicio de sesión con Google no está disponible temporalmente."
    override val authErrorShaMismatch = "La verificación de Google fue rechazada tras elegir la cuenta. Inténtalo de nuevo."
    override val authErrorNoAccount = "No hay una cuenta de Google disponible en este dispositivo."
    override val authErrorNetwork = "Error de red al conectar con Google. Comprueba tu Internet e inténtalo de nuevo."
    override val authErrorInterrupted = "La conexión con Google se interrumpió tras elegir la cuenta. Vuelve a intentarlo."
    override val updateAvailableTitle = "Actualización disponible"
    override val updateNewVersionLabel: (String) -> String = { v -> "Nexora Nexi $v está lista" }
    override val updateCurrentVsLatest: (String, String) -> String = { curr, next -> "Instalada: v$curr  →  Nueva: $next" }
    override val updateChoicePrompt = "¿Quieres descargar e instalar la nueva versión ahora o mantener tu versión actual?"
    override val updateInstallNowBtn = "Instalar"
    override val updateLaterBtn = "Más tarde"
    override val updateSkipVersionBtn = "Omitir esta versión"
    override val settingsUpdatesSection = "ACTUALIZACIONES"
    override val settingsUpdateNotifTitle = "Notificaciones de actualización"
    override val settingsUpdateNotifSubtitle = "Te avisa cuando se publica una nueva versión para elegir si instalarla."
    override val settingsCheckUpdateBtn = "Buscar actualizaciones"
    override val settingsCheckingUpdates = "Buscando…"
    override val settingsUpToDateMsg = "Tu aplicación está actualizada."
    override val settingsUpdateRepoNotSet = "Repositorio GitHub de releases (owner/repo)"
    override val settingsUpdateErrorMsg = "No se pudieron comprobar las actualizaciones ahora."
}

private object EnglishStrings : LocalizedStrings {
    override val language: AppLanguage = AppLanguage.EN
    override val authTagline = "Your collaborative AI duet"
    override val authSubtitle = "Think, code, plan, and meet in real time across French, Spanish, and English."
    override val authFeatureDuet = "Duet Agent"
    override val authFeatureCode = "Live Code"
    override val authFeatureTasks = "AI Tasks"
    override val authFeatureVisio = "Video Studio"
    override val signInWithGoogle = "Continue with Google"
    override val signingIn = "Signing in…"
    override val navDuet = "Chat"
    override val navTasks = "Tasks"
    override val navCode = "Code"
    override val navVisio = "Meet"
    override val save = "Save"
    override val cancel = "Cancel"
    override val create = "Create"
    override val delete = "Delete"
    override val edit = "Edit"
    override val close = "Close"
    override val copy = "Copy"
    override val copied = "Copied"
    override val share = "Share"
    override val retry = "Retry"
    override val search = "Search…"
    override val all = "All"
    override val loading = "Loading…"
    override val darkMode = "Dark"
    override val lightMode = "Light"
    override val accountTitle = "Account & Preferences"
    override val languageLabel = "Language"
    override val appearanceLabel = "Theme"
    override val signOut = "Sign out"
    override val projectsTitle = "Spaces"
    override val newProject = "New space"
    override val projectNameHint = "e.g. Mobile App"
    override val projectDescHint = "Goal or context…"
    override val noProjectsTitle = "Welcome to Nexora Nexi"
    override val noProjectsSubtitle = "Setting up your personal space to chat, code, and manage tasks."
    override val createFirstProject = "Create my space"
    override val deleteProjectConfirm = "Delete this space?"
    override val activeWorkspace = "My Space"
    override val duetTitle = "Nexora Nexi"
    override val duetSubtitle = "Personal assistant"
    override val duetPlaceholder = "Message Nexora Nexi…"
    override val duetContextOn = "Space linked"
    override val duetContextOff = "Free chat"
    override val duetClearChat = "New chat"
    override val duetStarterPrompts = listOf(
        "Design a real-time Kotlin Compose state architecture.",
        "Break this project launch down into 4 priority tasks.",
        "Write a Python snippet to verify secure webhook signatures.",
        "Draft the agenda for our next product sync meeting."
    )
    override val saveSnippetToCode = "Save to Code"
    override val snippetSaved = "Snippet saved to Code tab"
    override val duetWelcomeTitle = "Ready to collaborate?"
    override val duetWelcomeBody = "Ask technical questions, brainstorm architecture, or generate code and tasks linked to your project."
    override val thinkingStatus = "Nexora Nexi is thinking…"
    override val tasksTitle = "Task Board"
    override val addTask = "New task"
    override val generateTasksAi = "AI Plan"
    override val generateTasksTitle = "Plan with Nexora Nexi AI"
    override val generateTasksHint = "Describe a goal to break into actionable tasks…"
    override val generateNow = "Generate tasks"
    override val statusTodo = "To do"
    override val statusInProgress = "In progress"
    override val statusDone = "Done"
    override val priorityLow = "Low"
    override val priorityMedium = "Medium"
    override val priorityHigh = "High"
    override val priorityUrgent = "Urgent"
    override val taskTitleLabel = "Task title"
    override val taskDescLabel = "Details"
    override val taskAssigneeLabel = "Assignee (optional)"
    override val tasksEmptyTitle = "No tasks yet"
    override val tasksEmptySubtitle = "Add a task manually or let AI break down your next milestone."
    override val progressLabel = "Progress"
    override val tasksGeneratedMsg: (Int) -> String = { count -> "$count tasks created by AI" }
    override val codeTitle = "Code Hub"
    override val addSnippet = "New snippet"
    override val snippetTitleLabel = "Filename / title"
    override val snippetLanguageLabel = "Language"
    override val snippetCodeLabel = "Source code"
    override val snippetDescLabel = "Description (optional)"
    override val codeEmptyTitle = "No shared snippets"
    override val codeEmptySubtitle = "Share syntax-highlighted code, run AI reviews, or save snippets generated by Duet."
    override val aiExplain = "Explain"
    override val aiOptimize = "Optimize"
    override val aiReview = "Bug review"
    override val aiReviewResultTitle = "Nexora Nexi AI Analysis"
    override val linesLabel: (Int) -> String = { count -> "$count lines" }
    override val visioTitle = "Video Studio"
    override val newMeeting = "New session"
    override val meetingTitleLabel = "Meeting title"
    override val roomCodeLabel = "Room code"
    override val launchExternalRoom = "Join video room"
    override val cameraOn = "Camera on"
    override val cameraOff = "Camera off"
    override val micOn = "Mic on"
    override val micMuted = "Mic muted"
    override val permissionNeededTitle = "Camera & mic access"
    override val permissionNeededBody = "Allow camera for live preview and microphone for voice note dictation."
    override val grantPermissions = "Allow"
    override val meetingNotesLabel = "Meeting notes"
    override val meetingNotesHint = "Capture key decisions or dictate with your mic…"
    override val dictateNote = "Dictate"
    override val listeningStatus = "Listening…"
    override val summarizeWithAi = "Summarize & Extract tasks"
    override val aiSummaryTitle = "AI Summary"
    override val endMeeting = "End session"
    override val meetingActive = "Active"
    override val meetingEnded = "Ended"
    override val visioEmptyTitle = "Ready for a live session"
    override val visioEmptySubtitle = "Create a video room to preview your camera, invite your team, and summarize notes with AI."
    override val shareInvite = "Invite"
    override val meetingTasksCreatedMsg: (Int) -> String = { count -> "Summary ready · $count tasks added" }
    override val speechUnavailable = "Voice dictation is unavailable on this device."
    override val saveNotes = "Save notes"
    override val notesSaved = "Notes saved"
    override val inviteTemplate: (String, String, String?) -> String = { title, code, link ->
        val base = "Join the Nexora Nexi session \"$title\"\nRoom code: $code"
        if (!link.isNullOrBlank()) "$base\nLink: $link" else base
    }
    override val meetingLinkLabel = "Video link (Meet, Zoom, Teams…)"
    override val meetingLinkPlaceholder = "https://meet.google.com/..."
    override val invalidLinkError = "Enter a valid HTTPS URL."
    override val openMeetingLink = "Open link"
    override val openGoogleMeet = "Create Google Meet room"
    override val chooseProviderTitle = "Video meeting link"
    override val roomCodeCopied = "Room code copied"
    override val providerHintNote = "Start a reliable Google Meet room or paste your Zoom, Teams, or Meet link. Camera preview, voice dictation, and AI notes run right here."
    override val openCustomLinkHint = "Paste an HTTPS link (Meet, Zoom, Teams…)"
    override val greetingPrefix = "Welcome"
    override val agentReadyStatus = "Agent ready · Synced"
    override val agentThinkingStatus = "Analyzing context…"
    override val agentStreamingStatus = "Streaming live…"
    override val modeDuet = "Fast"
    override val modeCode = "Code"
    override val modePlan = "Plan"
    override val modeBrief = "Brief"
    override val pulseTasks: (Int) -> String = { n -> "$n tasks" }
    override val pulseCode: (Int) -> String = { n -> "$n snippets" }
    override val pulseVisio: (Int) -> String = { n -> "$n sessions" }
    override val extractTasksAction = "Create tasks"
    override val askDuetAboutThis = "Ask chat"
    override val voicePromptTooltip = "Dictate"
    override val capabilityTitles = listOf("Architecture", "Sprint Plan", "Code & Review", "Meet Brief")
    override val capabilitySubtitles = listOf(
        "Design real-time flows",
        "Break down key priorities",
        "Generate or audit code",
        "Prep your next sync"
    )
    override val openCodeHub = "Open in Code"
    override val openTasksBoard = "Open Tasks"
    override val openVisioStudio = "Open Studio"
    override val duetArtifactBadge = "Code ready"
    override val drawerNewChat = "New chat"
    override val drawerToolsSection = "TOOLS"
    override val drawerSpacesSection = "SPACES"
    override val drawerNewSpace = "New space"
    override val drawerOpenMenu = "Open menu"
    override val defaultWorkspaceName = "My Space"
    override val chatEmptyHeadline = "What can I help with?"
    override val quickActionLabels = listOf("Plan", "Code", "Brief", "Explore")
    override val quickActionSubtitles = listOf(
        "Break a goal into tasks",
        "Write or fix code fast",
        "Prep your next meeting",
        "Think through an idea"
    )
    override val contextChipShort = "Space"
    override val stopGeneration = "Stop"
    override val generationStoppedMsg = "Generation stopped"
    override val regenerateAction = "Regenerate"
    override val stepReadingContext = "Reading space…"
    override val stepThinking = "Thinking…"
    override val stepWriting = "Writing live…"
    override val approvalCardTitle = "Approval needed"
    override val approvalCardSubtitle = "Choose which tasks to add to your board:"
    override val approvalPreparing = "Preparing tasks for approval…"
    override val approvalApprove: (Int) -> String = { n -> "Approve ($n)" }
    override val approvalDismiss = "Dismiss"
    override val speedBadgeFirstToken: (String) -> String = { s -> "TTFT: $s" }
    override val onlineShort = "Online"
    override val stepBadgeListen = "1. Listen"
    override val stepBadgeThink = "2. Think"
    override val stepBadgeAct = "3. Act"
    override val mascotSpacesOrb = "Spaces"
    override val navApps = "Apps"
    override val appsTitle = "Apps & Actions"
    override val appsGoogleSection = "NATIVE GMAIL & CALENDAR"
    override val appsInstantSection = "QUICK APPROVED SHARE"
    override val appsConnected = "Connected"
    override val appsNotConnected = "Not connected"
    override val appsNativeReady = "Ready · Native mode"
    override val appsNativeGoogleNote = "AI drafts your message and opens Gmail or Google Calendar directly with no restricted permissions or warning screens."
    override val appsConnectGoogle = "Connect Gmail & Calendar"
    override val appsReadInbox = "Read latest 5 emails"
    override val appsViewEvents = "View upcoming events"
    override val appsDraftEmail = "Draft email"
    override val appsNewEvent = "New event"
    override val appsSummarizeInChat = "Summarize in chat"
    override val appsInstantNote = "The agent drafts first and asks for approval before opening WhatsApp, X, Instagram, Facebook, or SMS."
    override val appsActionBtnLabel = "Post / Send"
    override val appsSendNow = "Send now"
    override val appsApproveOpen = "Approve & Open"
    override val appsEmailSent = "Draft opened in your email app"
    override val appsEventCreated = "Event opened in your calendar app"
    override val appsCopiedPasteNote: (String) -> String = { app -> "Copied — paste it into $app" }
    override val appsPromptTitle: (String) -> String = { app -> "Draft for $app" }
    override val appsPromptHint = "e.g. Announce our new app release in an upbeat tone…"
    override val appsGenerateDraft = "Draft with AI"
    override val appsRecipientLabel = "Recipient (email or number)"
    override val appsSubjectLabel = "Subject"
    override val appsBodyLabel = "Message / Post"
    override val appsEventTitleLabel = "Event title"
    override val appsInHoursLabel: (Int) -> String = { h -> "In ${h}h" }
    override val appsNoEmails = "No recent emails found."
    override val appsNoEvents = "No upcoming events."
    override val appsActionSheetTitle = "Send or post to…"
    override val appsGoogleAuthorized = "Gmail & Google Calendar connected"
    override val appsReauthNeeded = "Reconnect Google to refresh access."
    override val navHome = "Home"
    override val navActivity = "Activity"
    override val navAgents = "Agents"
    override val speedFast = "Fast"
    override val speedBalanced = "Balanced"
    override val speedDeep = "Deep"
    override val homeQuickPromptHint = "Launch an idea or mission…"
    override val homeKpiActive = "Running"
    override val homeKpiAgents = "Agents"
    override val homeKpiTasks = "Tasks"
    override val homeKpiDone = "Done"
    override val homeRunningNow = "Running now"
    override val homeSeeAll = "See all"
    override val homeNoActiveMissions = "No active missions right now."
    override val homeLaunchMissionCta = "Launch mission"
    override val homeYourTeam = "Your AI team"
    override val homeAddAgent = "+ Agent"
    override val homeStudioSection = "STUDIO TOOLS"
    override val homeSpeedLabel = "Reasoning speed"
    override val homeRecentRuns = "RECENT RUNS"
    override val activityTitle = "Live Agent Work"
    override val activityBgTitle = "Background Execution"
    override val activityBgSubtitle = "Your agents keep working even when you close the app or lock your phone."
    override val activityWatchLabel = "Autonomous watch (15 min)"
    override val activityWatchActive = "Active · drains queued missions automatically"
    override val activityWatchHint = "Enable notifications to be alerted when a background mission finishes."
    override val activityNotifGrant = "Enable alerts"
    override val activityNewMission = "New mission"
    override val activityFilterAll = "All"
    override val activityFilterRunning = "Running"
    override val activityFilterQueued = "Queued"
    override val activityFilterDone = "Completed"
    override val activityEmptyTitle = "No missions launched yet"
    override val activityEmptySubtitle = "Assign work to Nexora Nexi or a sub-agent to watch progress live and keep it running in the background."
    override val activityConsoleTitle = "Execution log"
    override val activityResultTitle = "Deliverable"
    override val activityRunBg = "Run in background"
    override val activityPause = "Pause"
    override val activityRetry = "Retry"
    override val activityProgressLabel: (Int) -> String = { p -> "Progress · $p%" }
    override val missionDialogTitle = "Launch autonomous mission"
    override val missionTitleLabel = "Mission title"
    override val missionPromptLabel = "Detailed instructions for the agent…"
    override val missionAssignLabel = "Assigned agent"
    override val missionBgSwitch = "Continue in background"
    override val missionLaunchNow = "Launch mission"
    override val missionQueued = "Queued"
    override val missionRunning = "Running"
    override val missionCompleted = "Completed"
    override val missionFailed = "Failed"
    override val missionPaused = "Paused"
    override val missionDispatchedMsg = "Mission launched — running in background"
    override val missionBackgroundBadge = "Background"
    override val agentsTitle = "Agent Team"
    override val agentsOrchestratorSubtitle = "Main orchestrator · can spawn specialized sub-agents"
    override val agentsSpawnAi = "Auto-spawn team"
    override val agentsAddManual = "New agent"
    override val agentsSpawnDialogTitle = "Spawn agents with Nexora Nexi"
    override val agentsSpawnDialogHint = "Describe your goal (e.g. Launch my app, audit Kotlin code, and plan the sprint)…"
    override val agentsSpawnCta = "Generate AI team"
    override val agentsSpawnedMsg: (Int) -> String = { n -> "$n sub-agents created and ready!" }
    override val agentsEmptyTitle = "No sub-agents yet"
    override val agentsEmptySubtitle = "Create specialized agents (Research, Code, Writer, Social…) or let Nexora Nexi build your team."
    override val agentNameLabel = "Agent name"
    override val agentRoleTitleLabel = "Role title (e.g. X Growth)"
    override val agentInstructionsLabel = "Instructions / specialty"
    override val agentAccentLabel = "Accent color"
    override val agentAssignMission = "Assign mission"
    override val agentChatAction = "Chat"
    override val agentTogglePause = "Pause"
    override val agentToggleActivate = "Activate"
    override val agentStatusIdle = "Idle"
    override val agentStatusWorking = "Working"
    override val agentStatusPaused = "Paused"
    override val agentStatusDone = "Done"
    override val agentCompletedRuns: (Int) -> String = { n -> "$n completed" }
    override val agentCreateTitle = "Create sub-agent"
    override val agentEditTitle = "Edit sub-agent"
    override val roleResearch = "Research"
    override val roleCode = "Code"
    override val roleWriter = "Writer"
    override val roleSocial = "Social"
    override val rolePlanner = "Planner"
    override val roleAnalyst = "Analyst"
    override val roleCustom = "Custom"
    override val spawnFromReplyAction = "Spawn agents"
    override val mainAgentOption = "Nexora Nexi (Main)"
    override val autoSpawnTitle = "Autonomous agent creation"
    override val autoSpawnSubtitle = "Nexora Nexi can create sub-agents on its own and assign them roles whenever a task calls for it."
    override val autoSpawnChip = "Auto-agents"
    override val autoSpawnBannerTitle = "Agents created by Nexora Nexi"
    override val autoSpawnOpenTeam = "View team"
    override val autoSpawnCreatedMsg: (Int, String) -> String = { n, names -> "$n agent(s) created: $names" }
    override val appsDevSection = "CLOUD & DEVOPS"
    override val appsDevSubtitle = "Connect your dev platforms to inspect projects, open GitHub issues, or draft configs with AI."
    override val appsConfigureToken = "Connect"
    override val appsDisconnect = "Disconnect"
    override val appsTokenInputLabel = "Access token (API / PAT)"
    override val appsSecondaryGithub = "Default repo (e.g. user/repo)"
    override val appsSecondarySupabase = "Project URL (optional: https://xxx.supabase.co)"
    override val appsSecondaryVercel = "Team ID (optional)"
    override val appsSecondaryCloudflare = "Account note (optional)"
    override val appsSaveConnect = "Save & Sync"
    override val appsOpenDashboard = "Dashboard"
    override val appsDraftWithAi = "Draft with AI"
    override val appsSyncResources = "Refresh"
    override val appsSendSummaryToChat = "Analyze in chat"
    override val appsBuiltInLabel = "Built-in"
    override val appsSecurityNote = "Tokens stay encrypted locally on this device (Android Keystore) and are never shared."
    override val appsIssueCreated = "GitHub Issue created!"
    override val appsGithubIssueBtn = "Create GitHub Issue"
    override val appsRepoSlugLabel = "GitHub repo (owner/repo)"
    override val appsDevConnectHint = "Sign in on the official site and return here — the app automatically detects your access."
    override val appsDevSyncedMsg: (String) -> String = { app -> "$app synced successfully" }
    override val appsDevDisconnectedMsg: (String) -> String = { app -> "$app disconnected" }
    override val appsOpenAndConnect: (String) -> String = { app -> "Open $app & connect" }
    override val appsWaitingReturn = "Waiting for you to return from the browser… Copy your key and come right back."
    override val appsTokenDetectedTitle = "Access detected automatically"
    override val appsTokenDetectedBody = "Your key is ready. Tap below to connect and sync it with your bot."
    override val appsConnectNowBtn = "Connect now"
    override val appsManualPasteToggle = "Or paste a key manually"
    override val appsOneTapStepHint: (String) -> String = { app -> "1. Tap below  ·  2. Sign in on $app  ·  3. Return here" }
    override val appsHubTitle = "What your bot knows"
    override val appsHubSubtitle: (Int) -> String = { n -> "$n active service(s) · synced with Nexora Nexi" }
    override val appsHubAskBotBtn = "Ask the bot"
    override val appsHubAskBotPrompt = "List every app and platform you are currently connected to, summarize what you see in each, and suggest useful next actions."
    override val appsGithubDeviceHint = "Direct GitHub sign-in: enter this code on the opened page to authorize without copying tokens."
    override val appsGithubDeviceCodeCopied: (String) -> String = { code -> "Code $code copied — paste it on GitHub" }
    override val appsGithubDeviceWaiting = "Waiting for your approval on GitHub…"
    override val chatGroupChannel = "Group"
    override val chatGroupSubtitle = "Talk live with your entire agent team together."
    override val chatGroupMembersCount: (Int) -> String = { n -> "$n agents" }
    override val chatGroupEmptyTitle = "Team Group Chat"
    override val chatGroupEmptyNoAgents = "Create specialized agents for multi-agent collaboration, or start messaging here."
    override val chatPrivateBadge = "Private 1-on-1"
    override val chatPrivatePlaceholder: (String) -> String = { name -> "Private message to $name…" }
    override val chatGroupPlaceholder = "Message the agent group…"
    override val chatGroupCtaTitle = "Group Chat"
    override val chatGroupCtaSubtitle = "Talk with all your agents together"
    override val chatNewAgentPill = "+ Agent"
    override val chatGroupStarterPrompts = listOf(
        "Give me a quick 1-line priority update each.",
        "Split this launch into 3 crisp owner actions.",
        "Identify the top risk in my plan in 1 sentence each."
    )
    override val homeBriefingTitle = "Instant AI Briefing"
    override val homeBriefingSubtitle = "3-bullet live pulse of your tasks, missions & inbox."
    override val homeBriefingGenerate = "Generate pulse"
    override val globalSearchTitle = "Spotlight & Commands"
    override val globalSearchHint = "Search agents, missions, tasks, code, meet…"
    override val globalSearchCommands = "QUICK COMMANDS"
    override val globalSearchEmpty = "No matching items found."
    override val missionDiscussAction = "Discuss"
    override val mentionLabel = "Mention"
    override val navMedia = "Studio"
    override val mediaTitle = "AI Media Studio"
    override val mediaSubtitle = "Your agents generate images and playable MP4 reels ready to publish."
    override val mediaTypeImage = "AI Image"
    override val mediaTypeVideo = "MP4 Video Reel"
    override val mediaPromptLabel = "Describe the image or video…"
    override val mediaPromptHint = "e.g. Futuristic neon product launch poster for Nexora Nexi"
    override val mediaReferencePick = "Ref photo"
    override val mediaReferenceAttached = "Photo attached"
    override val mediaAgentStyleLabel = "Created by agent"
    override val mediaGenerateCta = "Generate"
    override val mediaGeneratingImage = "Synthesizing image…"
    override val mediaGeneratingVideo = "Creating MP4 reel (3 scenes)…"
    override val mediaEmptyTitle = "No media created yet"
    override val mediaEmptySubtitle = "Describe an image or video reel above, or ask any agent inside chat to create one."
    override val mediaPublishAction = "Publish"
    override val mediaAttachMediaBtn = "Attach photo/video"
    override val mediaGenerateInlineBtn = "Create AI image"
    override val mediaReadyBanner = "Media generated by agent"
    override val mediaOpenStudio = "Open Studio"
    override val webhookSection = "AUTOMATION & WEBHOOKS"
    override val webhookSubtitle = "Automate publishing directly to n8n, Make, or Zapier workflows."
    override val webhookTitle = "HTTPS Webhook"
    override val webhookUrlLabel = "HTTPS Webhook URL (e.g. https://hook.eu2.make.com/...)"
    override val webhookSecretLabel = "Secret / Bearer token (optional)"
    override val webhookLabelHint = "Workflow label (e.g. n8n Social)"
    override val webhookUrlError = "Enter a valid public HTTPS URL."
    override val webhookTestBtn = "Test"
    override val webhookSendNow = "Trigger Webhook"
    override val webhookSentMsg: (String) -> String = { status -> "Webhook executed ($status)" }
    override val webhookSavedMsg = "Encrypted HTTPS Webhook saved"
    override val bufferTitle = "Buffer (Multi-channel)"
    override val bufferSubtitle = "Schedule & publish posts to Instagram, X, Facebook, and LinkedIn in 1 tap."
    override val bufferTokenLabel = "Buffer API Key (Bearer)"
    override val bufferTokenHint = "Create your key in Buffer > Settings > API"
    override val bufferSyncBtn = "Sync channels"
    override val bufferScheduleBtn = "Send to Buffer"
    override val bufferQueueMode = "Add to Queue"
    override val bufferNowMode = "Share Now"
    override val bufferOpenAppBtn = "Open Buffer app"
    override val bufferScheduledMsg: (Int) -> String = { n -> "Scheduled in Buffer ($n channel(s))" }
    override val bufferSavedMsg = "Buffer connected & channels synced"
    override val bufferChannelsEmpty = "No social channels found on this Buffer account."
    override val durationRunningFor: (String, String) -> String = { agent, time -> "$agent · Running for $time" }
    override val durationRanFor: (String, String) -> String = { agent, time -> "$agent · Ran for $time" }
    override val thoughtForLabel: (String) -> String = { time -> "Thought for $time" }
    override val executionStepsTitle = "Live activity"
    override val executionChecklistTitle = "Execution checklist"
    override val missionDurationLabel = "Duration & autonomy"
    override val durationModeStandard = "Quick"
    override val durationModeHours = "Multi-hour"
    override val durationModeOvernight = "All night"
    override val missionHoursChip: (Int) -> String = { h -> "${h}h" }
    override val missionCycleBadge: (Int, Int) -> String = { c, t -> "Cycle $c/$t" }
    override val missionAdvanceCycleBtn = "Next cycle now"
    override val missionOvernightHint = "The agent chains deep autonomous work cycles in the background even when your phone is locked or closed."
    override val missionOvernightStartedMsg: (Int) -> String = { h -> "Autonomous mission started (${h}h background)" }
    override val navSettings = "Settings"
    override val settingsTitle = "Settings"
    override val settingsGeneralSection = "APPEARANCE & LANGUAGE"
    override val settingsAgentsSection = "AGENTS & AUTONOMY"
    override val settingsAboutSection = "ABOUT THIS APP"
    override val settingsAppNameLabel = "Application name"
    override val settingsVersionLabel = "Version"
    override val settingsPackageLabel = "Package name"
    override val settingsCopyrightNotice = "© 2026–2027 Aither Group · Nexora Nexi. All rights reserved."
    override val settingsWorkspaceRow = "Active space"
    override val settingsIntegrationsRow = "Integrations & Buffer"
    override val settingsLegalSection = "PRIVACY & LEGAL"
    override val settingsPrivacyPolicy = "Privacy Policy"
    override val settingsTermsOfService = "Terms of Service"
    override val settingsDataDeletionPage = "Data deletion page"
    override val settingsDeleteAccount = "Delete my account"
    override val settingsDeleteAccountTitle = "Permanently delete account?"
    override val settingsDeleteAccountMessage = "This will permanently erase your account, workspaces, tasks, code snippets, AI chats, sub-agents, missions, and local tokens. This cannot be undone."
    override val settingsDeleteAccountConfirm = "Delete permanently"
    override val settingsDeletingAccount = "Deleting…"
    override val settingsDeleteAccountSuccess = "Account and data deleted."
    override val settingsDeleteAccountReauth = "For security, please sign out and sign back in before deleting your account."
    override val settingsDeleteAccountError = "Could not delete your account right now. Please try again."
    override val authStudioByline = "Aither Group · Autonomous AI Suite"
    override val authErrorPlayServices = "Updated Google Play Services are required on this device."
    override val authErrorConfigMissing = "Google Sign-In configuration is currently unavailable."
    override val authErrorShaMismatch = "Google verification could not complete after account selection. Please try again."
    override val authErrorNoAccount = "No Google account available on this device."
    override val authErrorNetwork = "Network error reaching Google. Check your Internet connection and retry."
    override val authErrorInterrupted = "Google sign-in was interrupted after account selection. Please try again."
    override val updateAvailableTitle = "Update available"
    override val updateNewVersionLabel: (String) -> String = { v -> "Nexora Nexi $v is ready" }
    override val updateCurrentVsLatest: (String, String) -> String = { curr, next -> "Installed: v$curr  →  Latest: $next" }
    override val updateChoicePrompt = "Would you like to download and install the new release now, or keep your current version?"
    override val updateInstallNowBtn = "Install"
    override val updateLaterBtn = "Later"
    override val updateSkipVersionBtn = "Skip this version"
    override val settingsUpdatesSection = "UPDATES"
    override val settingsUpdateNotifTitle = "Update notifications"
    override val settingsUpdateNotifSubtitle = "Alerts you when a new version is published so you can choose to install it."
    override val settingsCheckUpdateBtn = "Check for updates"
    override val settingsCheckingUpdates = "Checking…"
    override val settingsUpToDateMsg = "Your app is up to date."
    override val settingsUpdateRepoNotSet = "GitHub releases repository (owner/repo)"
    override val settingsUpdateErrorMsg = "Unable to check for updates right now."
}
