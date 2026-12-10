/**
 * Module « Billets » : Billets PDF avec QR code signé et contrôle à l'entrée (E6).
 *
 * <p>Module Spring Modulith (≈ bounded context Symfony). Seules les classes publiques placées
 * directement dans ce package forment son API ; ses sous-packages sont internes et les autres
 * modules n'y ont pas accès (vérifié par ModularityTests).
 */
@ApplicationModule(displayName = "Billets")
package fr.webnet.billetterie.ticketing;

import org.springframework.modulith.ApplicationModule;
