package br.com.vdb.ticket.ticketapi.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;

@AnalyzeClasses(packages = "br.com.vdb.ticket.ticketapi", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    private static final String DOMAIN = "..domain..";
    private static final String APPLICATION = "..application..";
    private static final String PORTS_IN = "..application.port.in..";
    private static final String PORTS_OUT = "..application.port.out..";
    private static final String USE_CASE_IMPLEMENTATIONS = "..application.usecase..";
    private static final String ADAPTERS = "..adapter..";
    private static final String CONFIG = "..config..";

    @ArchTest
    static final ArchRule hexagonal_layers_are_respected = onionArchitecture()
            .domainModels("..domain.model..", "..domain.exception..", "..domain.constants..")
            .domainServices("..application.port..")
            .applicationServices(USE_CASE_IMPLEMENTATIONS)
            .adapter("web", "..adapter.in.web..")
            .adapter("messaging", "..adapter.in.messaging..")
            .adapter("scheduler", "..adapter.in.scheduler..")
            .adapter("persistence", "..adapter.out.persistence..")
            .adapter("keycloak", "..adapter.out.keycloak..")
            // config is the composition root: it wires the core services and may see every layer
            .ignoreDependency(resideInAPackage(CONFIG), alwaysTrue());

    @ArchTest
    static final ArchRule core_only_depends_on_java_and_itself = classes()
            .that().resideInAnyPackage(DOMAIN, APPLICATION)
            .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, APPLICATION, "java..");

    @ArchTest
    static final ArchRule ports_are_interfaces = classes()
            .that().resideInAnyPackage(PORTS_OUT)
            .should().beInterfaces();

    @ArchTest
    static final ArchRule use_cases_are_interfaces = classes()
            .that().resideInAPackage(PORTS_IN)
            .and().haveSimpleNameEndingWith("UseCase")
            .should().beInterfaces();

    @ArchTest
    static final ArchRule adapters_reach_the_core_only_through_ports = noClasses()
            .that().resideInAPackage(ADAPTERS)
            .should().dependOnClassesThat().resideInAPackage(USE_CASE_IMPLEMENTATIONS);

    @ArchTest
    static final ArchRule adapters_do_not_depend_on_configuration = noClasses()
            .that().resideInAPackage(ADAPTERS)
            .should().dependOnClassesThat().resideInAPackage(CONFIG);

    @ArchTest
    static final ArchRule outbound_adapters_implement_ports = classes()
            .that().haveSimpleNameEndingWith("Adapter")
            .and().resideInAPackage("..adapter.out..")
            .should().dependOnClassesThat().resideInAPackage(PORTS_OUT);

    @ArchTest
    static final ArchRule persistence_is_hidden_behind_its_adapter = noClasses()
            .that().resideOutsideOfPackage("..adapter.out.persistence..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.out.persistence..");

}
