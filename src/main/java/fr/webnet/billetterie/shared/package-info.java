/**
 * Noyau partagé (shared kernel) : petits types communs à tous les modules, comme Money ou les
 * identifiants typés.
 *
 * <p>Module « ouvert » : tous ses sous-packages sont utilisables par les autres modules. En
 * contrepartie, il ne dépend d'aucun autre module (allowedDependencies vide), et il ne contient que
 * du domaine : ni cas d'usage, ni infrastructure, ni web.
 */
@ApplicationModule(
    displayName = "Noyau partagé",
    type = ApplicationModule.Type.OPEN,
    allowedDependencies = {})
package fr.webnet.billetterie.shared;

import org.springframework.modulith.ApplicationModule;
