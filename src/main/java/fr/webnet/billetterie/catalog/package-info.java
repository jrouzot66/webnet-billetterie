/**
 * Module « Catalogue » : Salles, plans de salle, événements et catégories de places (E1).
 *
 * <p>Module Spring Modulith (≈ bounded context Symfony). Seules les classes publiques placées
 * directement dans ce package forment son API ; ses sous-packages sont internes et les autres
 * modules n'y ont pas accès (vérifié par ModularityTests).
 */
@ApplicationModule(displayName = "Catalogue")
package fr.webnet.billetterie.catalog;

import org.springframework.modulith.ApplicationModule;
