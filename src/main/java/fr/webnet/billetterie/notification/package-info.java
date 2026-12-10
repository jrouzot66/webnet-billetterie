/**
 * Module « Notifications » : Emails envoyés en réaction aux événements des autres modules (E6).
 *
 * <p>Module Spring Modulith (≈ bounded context Symfony). Seules les classes publiques placées
 * directement dans ce package forment son API ; ses sous-packages sont internes et les autres
 * modules n'y ont pas accès (vérifié par ModularityTests).
 */
@ApplicationModule(displayName = "Notifications")
package fr.webnet.billetterie.notification;

import org.springframework.modulith.ApplicationModule;
