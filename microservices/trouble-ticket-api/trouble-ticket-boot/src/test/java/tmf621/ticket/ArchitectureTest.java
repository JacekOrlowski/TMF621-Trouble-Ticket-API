package tmf621.ticket;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.conditions.ArchConditions.onlyHaveDependenciesInAnyPackage;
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
    void applicationRestrictsSpringToServiceAndTransactionAnnotations() {
        classes().that().resideInAPackage(APPLICATION)
                .should(onlyHaveDependenciesInAnyPackage(APPLICATION, DOMAIN, "java..")
                        .ignoreDependency(describe("@Service and @Transactional on application services",
                                ArchitectureTest::isAllowedServiceAnnotation)))
                .check(productionClasses);
    }

    private static boolean isAllowedServiceAnnotation(Dependency dependency) {
        var origin = dependency.getOriginClass();
        if (!origin.getPackageName().equals("tmf621.ticket.application.service")) {
            return false;
        }
        var target = dependency.getTargetClass();
        if (target.isEquivalentTo(Service.class)) {
            return origin.isAnnotatedWith(Service.class);
        }
        if (!origin.isAnnotatedWith(Transactional.class)) {
            return false;
        }
        // ArchUnit includes default enum values even when the annotation has no explicit arguments.
        return target.isEquivalentTo(Transactional.class)
                || (dependency.getDescription().contains(" has annotation member of type ")
                && (target.isEquivalentTo(Isolation.class) || target.isEquivalentTo(Propagation.class)));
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
