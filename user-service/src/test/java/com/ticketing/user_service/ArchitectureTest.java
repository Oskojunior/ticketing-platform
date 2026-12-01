package com.ticketing.user_service;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import org.springframework.data.repository.Repository;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Architecture rules checked on every build. If someone breaks the layering,
 * the build fails instead of the rule silently eroding.
 */
@AnalyzeClasses(packages = "com.ticketing.user_service", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	@ArchTest
	static final ArchRule layers = layeredArchitecture()
			.consideringOnlyDependenciesInLayers()
			.layer("Web").definedBy("..web..")
			.layer("Application").definedBy("..application..")
			.layer("Security").definedBy("..security..")
			.layer("Domain").definedBy("..domain..")
			.whereLayer("Web").mayNotBeAccessedByAnyLayer()
			.whereLayer("Application").mayOnlyBeAccessedByLayers("Web")
			// Web uses Security only for the IssuedToken value returned by login
			.whereLayer("Security").mayOnlyBeAccessedByLayers("Application", "Web")
			.whereLayer("Domain").mayOnlyBeAccessedByLayers("Web", "Application", "Security");

	@ArchTest
	static final ArchRule controllersDoNotUseRepositories = noClasses()
			.that().resideInAPackage("..web..")
			.should().dependOnClassesThat().areAssignableTo(Repository.class)
			.because("controllers go through the application layer, which owns transactions");

	@ArchTest
	static final ArchRule domainDoesNotKnowAboutHttp = noClasses()
			.that().resideInAPackage("..domain..")
			.should().dependOnClassesThat().resideInAnyPackage("org.springframework.web..", "org.springframework.http..")
			.because("HTTP is a concern of the web layer, not of the domain");

}
