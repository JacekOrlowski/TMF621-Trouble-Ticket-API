package tmf621.ticket;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {
    private static final String DOMAIN = "tmf621.ticket.domain..";
    private static final String APPLICATION = "tmf621.ticket.application..";
    private static final String INBOUND = "tmf621.ticket.adapter.in..";
    private static final String OPEN_API = "tmf621.api..";
    private static final String OUTBOUND = "tmf621.ticket.adapter.out..";

    private static final JavaClasses productionClasses = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("tmf621");

    @Test
    void domainDependsOnlyOnItselfAndJava() {
        classes().that().resideInAPackage(DOMAIN)
                .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, "java..")
                .check(productionClasses);
    }

    @Test
    void applicationDependsOnlyOnItselfDomainAndJava() {
        classes().that().resideInAPackage(APPLICATION)
                .should().onlyDependOnClassesThat().resideInAnyPackage(APPLICATION, DOMAIN, "java..")
                .check(productionClasses);
    }

    @Test
    void inboundAdaptersAndOpenApiDoNotDependOnOutboundAdapters() {
        noClasses().that().resideInAnyPackage(INBOUND, OPEN_API)
                .should().dependOnClassesThat().resideInAPackage(OUTBOUND)
                .check(productionClasses);
    }

    @Test
    void outboundAdaptersDoNotDependOnInboundAdaptersOrOpenApi() {
        noClasses().that().resideInAPackage(OUTBOUND)
                .should().dependOnClassesThat().resideInAnyPackage(INBOUND, OPEN_API)
                .check(productionClasses);
    }
}
