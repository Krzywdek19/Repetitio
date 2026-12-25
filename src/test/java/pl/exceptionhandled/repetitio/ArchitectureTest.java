package pl.exceptionhandled.repetitio;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTest {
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
        JavaClasses features = CLASSES.that(com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage(
                "..auth..", "..subject..", "..note..", "..flashcard..", "..learning.."));
        slices().matching("pl.exceptionhandled.repetitio.(*)..").should().beFreeOfCycles().check(features);
    }

    @Test
    void featuresShouldOnlyUseOtherFeaturesThroughInboundContracts() {
        for (String feature : java.util.List.of("auth", "subject", "note", "flashcard", "learning")) {
            for (String other : java.util.List.of("auth", "subject", "note", "flashcard", "learning")) {
                if (!feature.equals(other)) {
                    noClasses().that().resideInAPackage(".." + feature + "..")
                            .should().dependOnClassesThat().resideInAnyPackage(".." + other + ".adapter..",
                                    ".." + other + ".application.service..", ".." + other + ".application.port.out..",
                                    ".." + other + ".domain..").check(CLASSES);
                }
            }
        }
    }
}
