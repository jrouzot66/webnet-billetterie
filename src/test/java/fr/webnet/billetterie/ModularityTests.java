package fr.webnet.billetterie;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;
import org.springframework.modulith.docs.Documenter.DiagramOptions;
import org.springframework.modulith.docs.Documenter.DiagramOptions.ElementsWithoutRelationships;

/**
 * Vérifie les frontières entre modules avec Spring Modulith (≈ deptrac pour les bounded contexts).
 *
 * <p>Test rapide : il analyse le bytecode, sans démarrer Spring ni Docker.
 */
class ModularityTests {

  // Chaque sous-package direct de fr.webnet.billetterie est un module (catalog, booking…).
  static final ApplicationModules modules = ApplicationModules.of(BilletterieApplication.class);

  /**
   * Échoue si :
   *
   * <ul>
   *   <li>un module utilise une classe interne (un sous-package) d'un autre module ;
   *   <li>deux modules dépendent l'un de l'autre, directement ou en boucle ;
   *   <li>un module dépend d'un module non listé dans ses {@code allowedDependencies}.
   * </ul>
   */
  @Test
  void lesFrontieresEntreModulesSontRespectees() {
    modules.verify();
  }

  /**
   * Génère dans target/spring-modulith-docs un diagramme des modules (PlantUML, format C4) et une
   * fiche par module (asciidoc).
   */
  @Test
  void genereLaDocumentationDesModules() {
    // Par défaut, un module sans dépendance n'apparaît pas : on les affiche tous, même vides.
    DiagramOptions options =
        DiagramOptions.defaults()
            .withElementsWithoutRelationships(ElementsWithoutRelationships.VISIBLE);
    new Documenter(modules)
        .writeModulesAsPlantUml(options)
        .writeIndividualModulesAsPlantUml(options)
        .writeModuleCanvases();
  }
}
