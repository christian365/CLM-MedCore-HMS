package com.example.ui.localization

import com.example.data.preferences.AppLanguage

data class LocalizedLabels(
    val navDoctor: String,
    val navPatient: String,
    val navRadiology: String,
    val navAdmin: String,
    val doctorPortalTitle: String,
    val patientPortalTitle: String,
    val radiologyPortalTitle: String,
    val adminPortalTitle: String,
    val signInTitle: String,
    val registerTitle: String,
    val signOut: String
)

fun labelsFor(language: AppLanguage): LocalizedLabels = when (language) {
    AppLanguage.ENGLISH -> LocalizedLabels(
        navDoctor = "Doctor",
        navPatient = "Patient",
        navRadiology = "Radiology",
        navAdmin = "Admin",
        doctorPortalTitle = "Doctor Clinical Portal",
        patientPortalTitle = "Patient Care Portal",
        radiologyPortalTitle = "Radiology & PACS Viewer",
        adminPortalTitle = "Administrator Portal",
        signInTitle = "Sign In",
        registerTitle = "Register",
        signOut = "Sign Out"
    )
    AppLanguage.FRENCH -> LocalizedLabels(
        navDoctor = "Médecin",
        navPatient = "Patient",
        navRadiology = "Radiologie",
        navAdmin = "Admin",
        doctorPortalTitle = "Portail Clinique Médecin",
        patientPortalTitle = "Portail Soins Patient",
        radiologyPortalTitle = "Radiologie & PACS",
        adminPortalTitle = "Portail Administrateur",
        signInTitle = "Connexion",
        registerTitle = "Inscription",
        signOut = "Déconnexion"
    )
    AppLanguage.SPANISH -> LocalizedLabels(
        navDoctor = "Médico",
        navPatient = "Paciente",
        navRadiology = "Radiología",
        navAdmin = "Admin",
        doctorPortalTitle = "Portal Clínico Médico",
        patientPortalTitle = "Portal del Paciente",
        radiologyPortalTitle = "Radiología y PACS",
        adminPortalTitle = "Portal de Administrador",
        signInTitle = "Iniciar Sesión",
        registerTitle = "Registrarse",
        signOut = "Cerrar Sesión"
    )
    AppLanguage.PORTUGUESE -> LocalizedLabels(
        navDoctor = "Médico",
        navPatient = "Paciente",
        navRadiology = "Radiologia",
        navAdmin = "Admin",
        doctorPortalTitle = "Portal Clínico Médico",
        patientPortalTitle = "Portal do Paciente",
        radiologyPortalTitle = "Radiologia & PACS",
        adminPortalTitle = "Portal do Administrador",
        signInTitle = "Entrar",
        registerTitle = "Registrar",
        signOut = "Sair"
    )
    AppLanguage.SWAHILI -> LocalizedLabels(
        navDoctor = "Daktari",
        navPatient = "Mgonjwa",
        navRadiology = "Radiolojia",
        navAdmin = "Msimamizi",
        doctorPortalTitle = "Kituo cha Daktari",
        patientPortalTitle = "Kituo cha Mgonjwa",
        radiologyPortalTitle = "Radiolojia na PACS",
        adminPortalTitle = "Kituo cha Msimamizi",
        signInTitle = "Ingia",
        registerTitle = "Sajili",
        signOut = "Toka"
    )
}
