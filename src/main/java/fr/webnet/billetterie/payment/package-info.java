/**
 * Module « Paiement » : Paiement simulé, idempotence, webhook signé, traitement asynchrone (E5).
 *
 * <p>Module Spring Modulith (≈ bounded context Symfony). Seules les classes publiques placées
 * directement dans ce package forment son API ; ses sous-packages sont internes et les autres
 * modules n'y ont pas accès (vérifié par ModularityTests).
 */
@ApplicationModule(displayName = "Paiement")
package fr.webnet.billetterie.payment;

import org.springframework.modulith.ApplicationModule;
