/**
 * Module « Réservation » : Réservations temporaires (hold), commandes et leur machine à états (E3).
 *
 * <p>Module Spring Modulith (≈ bounded context Symfony). Seules les classes publiques placées
 * directement dans ce package forment son API ; ses sous-packages sont internes et les autres
 * modules n'y ont pas accès (vérifié par ModularityTests).
 */
@ApplicationModule(displayName = "Réservation")
package fr.webnet.billetterie.booking;

import org.springframework.modulith.ApplicationModule;
