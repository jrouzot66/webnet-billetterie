package fr.webnet.billetterie;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;
import org.springframework.modulith.docs.Documenter.DiagramOptions;
import org.springframework.modulith.docs.Documenter.DiagramOptions.ElementsWithoutRelationships;
import org.springframework.modulith.docs.Documenter.Options;

/**
 * Vérifie les frontières entre modules avec Spring Modulith (≈ deptrac pour les bounded contexts).
 *
 * <p>Test rapide : il analyse le bytecode, sans démarrer Spring ni Docker.
 */
class ModularityTests {

  // Chaque sous-package direct de fr.webnet.billetterie est un module (catalog, booking…).
  // Champ d'instance, pas static : si l'analyse échoue, JUnit affiche la vraie erreur de Modulith
  // dans chaque test, au lieu d'un ExceptionInInitializerError peu parlant.
  private final ApplicationModules modules = ApplicationModules.of(BilletterieApplication.class);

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
   * Vérifie que la documentation est bien produite : le diagramme d'ensemble, puis un diagramme et
   * une fiche par module. Un dossier temporaire garantit qu'on ne lit pas les fichiers d'une
   * exécution précédente.
   */
  @Test
  void genereUnDiagrammeEtUneFicheParModule(@TempDir Path dossier) {
    documenter(Options.defaults().withOutputFolder(dossier.toString()));

    assertThat(dossier.resolve("components.puml")).isNotEmptyFile();
    modules.forEach(module -> {
      String nom = "module-" + module.getIdentifier();
      assertThat(dossier.resolve(nom + ".puml")).isNotEmptyFile();
      assertThat(dossier.resolve(nom + ".adoc")).isNotEmptyFile();
    });
  }

  /** Écrit la documentation à son emplacement habituel : target/spring-modulith-docs. */
  @Test
  void genereLaDocumentationDesModules() {
    documenter(Options.defaults());
  }

  private void documenter(Options sortie) {
    // Par défaut, un module sans dépendance n'apparaît pas : on les affiche tous, même vides.
    DiagramOptions options =
        DiagramOptions.defaults()
            .withElementsWithoutRelationships(ElementsWithoutRelationships.VISIBLE);
    new Documenter(modules, sortie)
        .writeModulesAsPlantUml(options)
        .writeIndividualModulesAsPlantUml(options)
        .writeModuleCanvases();
  }
}
