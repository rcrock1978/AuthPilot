package com.authpilot.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Enforces the bounded-context dependency rule from Constitution Principle II.
 *
 * Direction: domain ← application ← infrastructure ← presentation.
 * Bounded contexts (pa-payer-rules, pa-packet-assembly, pa-submission-tracking,
 * pa-appeals, pa-reporting) MUST NOT depend on each other directly; cross-context
 * collaboration goes through shared/ and async events.
 */
class BoundedContextRulesTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("com.authpilot");

    @Test
    void domain_must_not_depend_on_infrastructure_or_presentation() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
            .orShould().dependOnClassesThat().resideInAPackage("..presentation..");
        rule.check(CLASSES);
    }

    @Test
    void application_must_not_depend_on_presentation() {
        ArchRule rule = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..presentation..");
        rule.check(CLASSES);
    }

    @Test
    void bounded_contexts_must_not_depend_on_each_other() {
        String[] contexts = {
            "com.authpilot.pa_payer_rules",
            "com.authpilot.pa_packet_assembly",
            "com.authpilot.pa_submission_tracking",
            "com.authpilot.pa_appeals",
            "com.authpilot.pa_reporting"
        };
        for (String from : contexts) {
            for (String to : contexts) {
                if (from.equals(to)) continue;
                ArchRule rule = noClasses()
                    .that().resideInAPackage(from + "..")
                    .should().dependOnClassesThat().resideInAPackage(to + "..");
                rule.check(CLASSES);
            }
        }
    }
}
