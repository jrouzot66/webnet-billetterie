package fr.webnet.billetterie;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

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
 * <p>allowEmptyShould(true) : tant que le squelette ne contient aucune classe dans ces couches, les
 * règles n'ont rien à vérifier ; sans cette option, ArchUnit échouerait pour « règle vide ».
 */
class ArchitectureTests {

  // Analyse le bytecode du code de production (sans les classes de test).
  static final JavaClasses classes =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("fr.webnet.billetterie");

  @Test
  void leDomaineNeDependNiDeSpringNiDeJpa() {
    ArchRule regle =
        noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "jakarta.persistence..")
            .because("le domaine est du Java pur, testable sans framework")
            .allowEmptyShould(true);
    regle.check(classes);
  }

  @Test
  void leDomaineNeDependDAucuneAutreCouche() {
    ArchRule regle =
        noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..application..", "..infrastructure..", "..web..")
            .because(
                "le domaine est le centre de l'hexagone : les autres couches dépendent de lui, pas l'inverse")
            .allowEmptyShould(true);
    regle.check(classes);
  }

  @Test
  void lApplicationNeDependNiDeLInfrastructureNiDuWeb() {
    ArchRule regle =
        noClasses()
            .that()
            .resideInAPackage("..application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..infrastructure..", "..web..")
            .because(
                "les cas d'usage passent par des ports (interfaces) que l'infrastructure implémente")
            .allowEmptyShould(true);
    regle.check(classes);
  }
}
