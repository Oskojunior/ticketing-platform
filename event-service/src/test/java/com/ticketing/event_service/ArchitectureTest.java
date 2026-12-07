package com.ticketing.event_service;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import org.springframework.data.repository.Repository;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.ticketing.event_service", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	@ArchTest
	static final ArchRule layers = layeredArchitecture()
			.consideringOnlyDependenciesInLayers()
			.layer("Web").definedBy("..web..")
			.layer("Application").definedBy("..application..")
			.layer("Domain").definedBy("..domain..")
			.layer("Security").definedBy("..security..")
			.whereLayer("Web").mayNotBeAccessedByAnyLayer()
			.whereLayer("Application").mayOnlyBeAccessedByLayers("Web")
			.whereLayer("Domain").mayOnlyBeAccessedByLayers("Web", "Application")
			.whereLayer("Security").mayOnlyBeAccessedByLayers("Web");

	@ArchTest
	static final ArchRule applicationLayerDoesNotDependOnSpringSecurity = noClasses()
			.that().resideInAPackage("..application..")
			.should().dependOnClassesThat().resideInAPackage("org.springframework.security..")
			.because("services take plain user ids, so they stay testable without a security context");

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
