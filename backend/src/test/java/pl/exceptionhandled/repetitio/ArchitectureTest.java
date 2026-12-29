package pl.exceptionhandled.repetitio;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTest {
    private static final String ROOT = "pl.exceptionhandled.repetitio.";
    private static final List<String> FEATURES = List.of("auth", "subject", "note", "flashcard", "learning", "planning");
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("pl.exceptionhandled.repetitio");

    @Test
    void domainShouldBeIndependentOfFrameworksAndAdapters() {
        noClasses().that().resideInAPackage("..domain..").should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "tools.jackson..",
                        "..adapter..", "..application..", "..configuration..").check(CLASSES);
    }

    @Test
    void applicationAndWebShouldNotDependOnPersistenceImplementations() {
        noClasses().that().resideInAPackage("..application..").should().dependOnClassesThat()
                .resideInAnyPackage("..adapter..", "jakarta.persistence..", "org.springframework.data..").check(CLASSES);
        noClasses().that().resideInAPackage("..adapter.in.web..").should().dependOnClassesThat()
                .resideInAPackage("..adapter.out.persistence..").check(CLASSES);
    }

    @Test
    void businessFeaturesShouldHaveNoDependencyCycles() {
        String[] packages = FEATURES.stream().map(name -> ROOT + name + "..").toArray(String[]::new);
        JavaClasses features = CLASSES.that(resideInAnyPackage(packages));
        slices().matching("pl.exceptionhandled.repetitio.(*)..").should().beFreeOfCycles().check(features);
    }

    @Test
    void featuresShouldOnlyUseOtherFeaturesThroughInboundContracts() {
        for (String feature : FEATURES) {
            for (String other : FEATURES) {
                if (!feature.equals(other)) {
                    var internal = resideInAPackage(ROOT + other + "..")
                            .and(not(resideInAPackage(ROOT + other + ".application.port.in..")));
                    noClasses().that().resideInAPackage(ROOT + feature + "..")
                            .should().dependOnClassesThat(internal).check(CLASSES);
                }
            }
        }
    }

    @Test
    void learningDomainOnlyUsesDomainTypesAndCoreJava() {
        classes().that().resideInAPackage(ROOT + "learning.domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        ROOT + "learning.domain..", ROOT + "shared.domain..",
                        "java.lang..", "java.math..", "java.time..", "java.util..").check(CLASSES);
    }

    @Test
    void planningDomainOnlyUsesDomainTypesAndCoreJava() {
        classes().that().resideInAPackage(ROOT + "planning.domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        ROOT + "planning.domain..", ROOT + "shared.domain..",
                        "java.lang..", "java.math..", "java.time..", "java.util..").check(CLASSES);
        noClasses().that().resideInAPackage(ROOT + "learning..").should()
                .dependOnClassesThat().resideInAPackage(ROOT + "planning..").check(CLASSES);
    }
}
