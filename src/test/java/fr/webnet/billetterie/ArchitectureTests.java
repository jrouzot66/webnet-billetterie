package fr.webnet.billetterie;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

/**
 * Règles de l'architecture hexagonale à l'intérieur de chaque module, vérifiées avec ArchUnit (≈
 * deptrac avec des couches). Spring Modulith contrôle les frontières entre modules ; ArchUnit
 * contrôle ici les couches d'un même module.
 *
 * <p>Dans les motifs de packages d'ArchUnit, {@code *} remplace un seul nom de package (sans point)
 * et {@code ..} un nombre quelconque de packages, zéro compris.
 */
class ArchitectureTests {

  private static final String RACINE = "fr.webnet.billetterie";

  // Analyse le bytecode du code de production (sans les classes de test).
  static final JavaClasses classes =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages(RACINE);

  /**
   * Liste blanche plutôt que liste noire : on ne peut pas énumérer toutes les bibliothèques à
   * interdire (Spring, Hibernate, Jackson…), alors on énumère ce qui est permis. Un domaine ne peut
   * pas utiliser le domaine d'un autre module : Spring Modulith l'interdit déjà (sous-package
   * interne).
   */
  @Test
  void leDomaineNUtiliseQueJavaEtDuDomaine() {
    ArchRule regle =
        classes()
            .that()
            .resideInAPackage(RACINE + "..domain..")
            .should()
            .onlyDependOnClassesThat()
            .resideInAnyPackage("java..", RACINE + "..domain..")
            .because("le domaine est du Java pur, testable sans framework");
    regle.check(classes);
  }

  /**
   * Les quatre couches de l'hexagone et qui a le droit d'utiliser qui. Seules les dépendances entre
   * couches sont regardées : celles vers Spring ou le JDK relèvent d'autres règles.
   */
  @Test
  void lesCouchesSontRespectees() {
    ArchRule regle =
        layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            // Une couche encore vide (aucune classe dans les web/ aujourd'hui) n'est pas une
            // erreur.
            .withOptionalLayers(true)
            .layer("Web")
            .definedBy(RACINE + ".*.web..")
            .layer("Application")
            .definedBy(RACINE + ".*.application..")
            .layer("Domaine")
            .definedBy(RACINE + ".*.domain..")
            .layer("Infrastructure")
            .definedBy(RACINE + ".*.infrastructure..")
            // Le web et l'infrastructure sont deux adaptateurs : aucun ne connaît l'autre.
            .whereLayer("Web")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Infrastructure")
            .mayNotBeAccessedByAnyLayer()
            // Les cas d'usage sont appelés par le web et implémentés (ports) par l'infrastructure.
            .whereLayer("Application")
            .mayOnlyBeAccessedByLayers("Web", "Infrastructure")
            // Le domaine est au centre : tout le monde peut l'utiliser, lui n'utilise personne.
            .whereLayer("Domaine")
            .mayOnlyBeAccessedByLayers("Web", "Application", "Infrastructure")
            .because("une couche ne dépend que des couches plus proches du centre de l'hexagone");
    regle.check(classes);
  }

  /**
   * Sans cette règle, un package mal nommé ({@code catalog.domaine}, {@code catalog.model}…)
   * échapperait à toutes les autres.
   */
  @Test
  void chaqueClasseDUnModuleEstDansUneCoucheConnue() {
    ArchRule regle =
        classes()
            .that()
            .resideInAPackage(RACINE + ".*..")
            .should()
            .resideInAnyPackage(
                RACINE + ".*", // racine du module : son API publique
                RACINE + ".*.domain..",
                RACINE + ".*.application..",
                RACINE + ".*.infrastructure..",
                RACINE + ".*.web..")
            .because("un module ne contient que son API et les quatre couches de l'hexagone");
    regle.check(classes);
  }

  @Test
  void leNoyauPartageNeContientQueDuDomaine() {
    ArchRule regle =
        classes()
            .that()
            .resideInAPackage(RACINE + ".shared..")
            .should()
            .resideInAnyPackage(RACINE + ".shared", RACINE + ".shared.domain..")
            .because(
                "shared est utilisable par tous les modules : il ne porte ni cas d'usage, ni"
                    + " adaptateur");
    regle.check(classes);
  }
}
