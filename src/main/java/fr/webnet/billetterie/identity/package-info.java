/**
 * Module « Identité » : Utilisateurs, rôles et authentification JWT (E2).
 *
 * <p>Module Spring Modulith (≈ bounded context Symfony). Seules les classes publiques placées
 * directement dans ce package forment son API ; ses sous-packages sont internes et les autres
 * modules n'y ont pas accès (vérifié par ModularityTests).
 */
@ApplicationModule(displayName = "Identité")
package fr.webnet.billetterie.identity;

import org.springframework.modulith.ApplicationModule;
