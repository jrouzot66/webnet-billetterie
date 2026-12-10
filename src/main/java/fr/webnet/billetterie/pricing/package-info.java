/**
 * Module « Prix » : Calcul du prix par une chaîne de règles ordonnées : early bird, groupe, code
 * promo, frais (E4).
 *
 * <p>Module Spring Modulith (≈ bounded context Symfony). Seules les classes publiques placées
 * directement dans ce package forment son API ; ses sous-packages sont internes et les autres
 * modules n'y ont pas accès (vérifié par ModularityTests).
 */
@ApplicationModule(displayName = "Prix")
package fr.webnet.billetterie.pricing;

import org.springframework.modulith.ApplicationModule;
