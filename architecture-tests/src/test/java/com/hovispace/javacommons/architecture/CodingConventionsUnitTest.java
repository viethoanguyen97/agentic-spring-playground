package com.hovispace.javacommons.architecture;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The conventions from CLAUDE.md, checked against the production classes of every module.
 * A failure message names the class and the rule; the "because" text says where the rule comes from.
 */
@AnalyzeClasses(packages = "com.hovispace.javacommons", importOptions = ImportOption.DoNotIncludeTests.class)
public class CodingConventionsUnitTest {

    // Data classes are exempt: JPA, Jackson and GraphQL map their field names to columns and properties.
    private static final DescribedPredicate<JavaField> DECLARED_IN_BEHAVIOUR_CLASS =
            new DescribedPredicate<>(
                    "are declared in a class outside entity/model/dto packages, not a record or enum, and not synthetic") {
                @Override
                public boolean test(JavaField field) {
                    String packageName = field.getOwner().getPackageName();
                    return !field.getOwner().isEnum()
                            && !field.getOwner().isAssignableTo(Record.class)
                            && !field.getModifiers().contains(JavaModifier.SYNTHETIC)
                            && !packageName.matches(".*\\.(entity|model|dto)(\\..*)?");
                }
            };

    @ArchTest
    static final ArchRule private_instance_fields_start_with_underscore = fields().that()
            .arePrivate()
            .and()
            .areNotStatic()
            .and(DECLARED_IN_BEHAVIOUR_CLASS)
            .should()
            .haveNameMatching("_.+")
            .because("CLAUDE.md: private instance fields use an underscore prefix, e.g. _employeeRepository");

    @ArchTest
    static final ArchRule jakarta_not_javax = noClasses()
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "javax.persistence..",
                    "javax.inject..",
                    "javax.annotation..",
                    "javax.validation..",
                    "javax.servlet..",
                    "javax.transaction..")
            .because("CLAUDE.md: JPA, injection and servlet APIs use the jakarta.* namespace");

    @ArchTest
    static final ArchRule no_field_injection = noFields()
            .should()
            .beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
            .because("inject through the constructor, so classes can be built in unit tests without Spring");

    @ArchTest
    static final ArchRule no_enable_batch_processing = noClasses()
            .should()
            .beAnnotatedWith("org.springframework.batch.core.configuration.annotation.EnableBatchProcessing")
            .because("CLAUDE.md: @EnableBatchProcessing switches off Spring Boot's batch auto-configuration");

    @ArchTest
    static final ArchRule configuration_classes_live_in_config_package = classes()
            .that()
            .areAnnotatedWith("org.springframework.context.annotation.Configuration")
            .should()
            .resideInAnyPackage("..config..", "..configuration..")
            .because("CLAUDE.md: @Configuration classes go in a config package");

    @ArchTest
    static final ArchRule rest_controllers_are_named_controller = classes()
            .that()
            .areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
            .should()
            .haveSimpleNameEndingWith("Controller")
            .allowEmptyShould(true)
            .because("CLAUDE.md: controllers are named *Controller");

    // Only @RestController classes: GraphQL resolvers are @Controller classes that return entities on purpose.
    private static final ArchCondition<JavaMethod> NOT_USE_ENTITY_TYPES_IN_SIGNATURE =
            new ArchCondition<>("not use a class from an entity package as return type or parameter") {
                @Override
                public void check(JavaMethod method, ConditionEvents events) {
                    Set<JavaClass> involved =
                            new LinkedHashSet<>(method.getReturnType().getAllInvolvedRawTypes());
                    method.getParameterTypes().forEach(type -> involved.addAll(type.getAllInvolvedRawTypes()));
                    involved.stream()
                            .filter(type -> type.getPackageName().matches(".*\\.entity(\\..*)?"))
                            .forEach(type -> events.add(SimpleConditionEvent.violated(
                                    method, method.getFullName() + " uses entity " + type.getName())));
                }
            };

    @ArchTest
    static final ArchRule rest_controllers_do_not_expose_entities = methods()
            .that()
            .arePublic()
            .and()
            .areDeclaredInClassesThat()
            .areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
            .should(NOT_USE_ENTITY_TYPES_IN_SIGNATURE)
            .allowEmptyShould(true)
            .because("issue #88: REST controllers take and return DTOs, not entities;"
                    + " GraphQL @Controller resolvers return entities on purpose and are not covered");

    @ArchTest
    static final ArchRule service_impls_implement_a_service = classes()
            .that()
            .haveSimpleNameEndingWith("ServiceImpl")
            .should()
            .implement(simpleNameEndingWith("Service"))
            .allowEmptyShould(true)
            .because("CLAUDE.md: *ServiceImpl implements its *Service interface");

    // Matches by target type: bytecode names the static type (IOException.printStackTrace()), not Throwable.
    @ArchTest
    static final ArchRule no_console_output_or_print_stack_trace = noClasses()
            .should()
            .accessField(System.class, "out")
            .orShould()
            .accessField(System.class, "err")
            .orShould()
            .callMethodWhere(target(name("printStackTrace")).and(target(owner(assignableTo(Throwable.class)))))
            .because("issue #90: production code logs through SLF4J, so lines reach the configured format"
                    + " and carry the trace id");
}
