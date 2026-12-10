package fr.webnet.billetterie;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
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

  private static final String DOMAINE = RACINE + ".*.domain..";

  /**
   * Liste blanche plutôt que liste noire : on ne peut pas énumérer toutes les bibliothèques à
   * interdire (Spring, Hibernate, Jackson…), alors on énumère ce qui est permis. Un domaine ne peut
   * pas utiliser le domaine d'un autre module : Spring Modulith l'interdit déjà (sous-package
   * interne).
   *
   * <p>Les {@code package-info} sont mis à part : ils portent des annotations de métadonnées (par
   * exemple {@code @NamedInterface} de Modulith pour exposer un domaine), pas du code. Les
   * annotations de nullité JSpecify sont permises : elles n'ont aucun effet à l'exécution.
   */
  @Test
  void leDomaineNUtiliseQueJavaEtDuDomaine() {
    ArchRule regle =
        classes()
            .that()
            .resideInAPackage(DOMAINE)
            .and()
            .doNotHaveSimpleName("package-info")
            .should()
            .onlyDependOnClassesThat()
            .resideInAnyPackage("java..", "org.jspecify.annotations..", DOMAINE)
            .because("le domaine est du Java pur, testable sans framework");
    regle.check(classes);
  }

  /**
   * {@code java..} est large : le JDK contient aussi de quoi parler à une base, au réseau ou au
   * disque. Le domaine n'en a pas besoin : ce sont des adaptateurs, donc de l'infrastructure.
   */
  @Test
  void leDomaineNeFaitAucuneEntreeSortie() {
    ArchRule regle =
        noClasses()
            .that()
            .resideInAPackage(DOMAINE)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "java.sql..", "java.net..", "java.nio.file..", "java.util.logging..", "java.rmi..")
            .because("le domaine se teste sans base, sans réseau et sans fichiers");
    regle.check(classes);
  }

  /**
   * Les quatre couches de l'hexagone, plus la racine de chaque module (son API publique), et qui a
   * le droit d'utiliser qui. Seules les dépendances entre couches sont regardées : celles vers
   * Spring ou le JDK relèvent d'autres règles.
   *
   * <p>La racine est une couche à part entière : sinon, une façade publique pourrait appeler
   * l'infrastructure et servir de passage détourné au web, sans qu'aucune règle ne le voie.
   */
  @Test
  void lesCouchesSontRespectees() {
    ArchRule regle =
        layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            // Une couche encore vide (aucune classe dans les web/ aujourd'hui) n'est pas une
            // erreur.
            .withOptionalLayers(true)
            // RACINE + ".*" : exactement le package racine d'un module (catalog, booking…).
            .layer("API")
            .definedBy(RACINE + ".*")
            .layer("Web")
            .definedBy(RACINE + ".*.web..")
            .layer("Application")
            .definedBy(RACINE + ".*.application..")
            .layer("Domaine")
            .definedBy(DOMAINE)
            .layer("Infrastructure")
            .definedBy(RACINE + ".*.infrastructure..")
            // Le web et l'infrastructure sont deux adaptateurs : aucun ne connaît l'autre, et l'API
            // publique d'un module ne les connaît pas non plus.
            .whereLayer("Web")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Infrastructure")
            .mayNotBeAccessedByAnyLayer()
            // Les cas d'usage sont appelés par le web et par l'API publique, et implémentés (ports)
            // par l'infrastructure.
            .whereLayer("Application")
            .mayOnlyBeAccessedByLayers("API", "Web", "Infrastructure")
            // Le domaine est au centre : tout le monde peut l'utiliser, lui n'utilise personne.
            .whereLayer("Domaine")
            .mayOnlyBeAccessedByLayers("API", "Web", "Application", "Infrastructure")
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
