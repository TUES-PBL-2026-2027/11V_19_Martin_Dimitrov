package com.notiflow;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "com.notiflow", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainIsPlainJava = classes().that().resideInAPackage("..domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..", "com.notiflow.shared");

    @ArchTest
    static final ArchRule applicationIsIndependentOfAdapters = noClasses().that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapters..", "jakarta.persistence..", "jakarta.servlet..",
                    "org.hibernate..", "org.springframework.data..", "org.springframework.jdbc..",
                    "org.springframework.web..", "org.springframework.http..");

    @ArchTest
    static final ArchRule adaptersDoNotUseEachOther = slices().matching("com.notiflow.(*).adapters.(*)..")
            .should().notDependOnEachOther();

    @ArchTest
    static final ArchRule modulesHaveNoCycles = slices().matching("com.notiflow.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule modulesUseOnlyInterfacesAndEventsOfOthers = classes()
            .should(onlyUsePublishedTypesOfOtherModules());

    @ArchTest
    static final ArchRule notificationsDoNotKnowDelivery = noClasses().that().resideInAPackage("..notifications..")
            .should().dependOnClassesThat().resideInAPackage("..delivery..");

    @ArchTest
    static final ArchRule nothingDependsOnTimeline = noClasses().that().resideOutsideOfPackage("..timeline..")
            .should().dependOnClassesThat().resideInAPackage("..timeline..");

    @ArchTest
    static final ArchRule timelineHasNoTables = noClasses().that().resideInAPackage("..timeline..")
            .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..", "org.springframework.data..",
                    "org.springframework.jdbc..");

    private static boolean isPublishedByItsModule(JavaClass target) {
        boolean isContract = target.isInterface() || target.isRecord() || target.isEnum();
        return isContract && (target.getPackageName().endsWith(".application")
                || target.getPackageName().endsWith(".domain.event"));
    }

    private static ArchCondition<JavaClass> onlyUsePublishedTypesOfOtherModules() {
        return new ArchCondition<>("only use application interfaces, their data types and events of other modules") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                origin.getDirectDependenciesFromSelf().stream()
                        .filter(dependency -> isInAnotherModule(origin, dependency.getTargetClass()))
                        .filter(dependency -> !isPublishedByItsModule(dependency.getTargetClass()))
                        .forEach(dependency -> events.add(
                                SimpleConditionEvent.violated(origin, dependency.getDescription())));
            }
        };
    }

    private static boolean isInAnotherModule(JavaClass origin, JavaClass target) {
        String targetModule = moduleOf(target);
        return !targetModule.isEmpty() && !targetModule.equals("shared") && !targetModule.equals(moduleOf(origin));
    }

    private static String moduleOf(JavaClass javaClass) {
        String name = javaClass.getPackageName();
        return name.startsWith("com.notiflow.") ? name.split("\\.")[2] : "";
    }
}
