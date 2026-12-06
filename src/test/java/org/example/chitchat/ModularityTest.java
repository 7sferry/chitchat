package org.example.chitchat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(SoftAssertionsExtension.class)
class ModularityTest{
	private static final ApplicationModules MODULES = ApplicationModules.of(ChitchatApplication.class);
	private static final JavaClasses CLASSES = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages("org.example.chitchat");

	@InjectSoftAssertions
	private BDDSoftAssertions softly;

	@Test
	void givenTheLayerPackages_thenCoreDomainGatewayAndWebAreTheModules(){
		softly.then(MODULES.stream().map(ApplicationModule::getIdentifier).map(Object::toString))
				.containsExactlyInAnyOrder("core", "domain", "gateway", "web");
	}

	@Test
	void givenTheDeclaredModules_whenVerified_thenNoModuleBreaksItsAllowedDependenciesOrFormsACycle(){
		softly.thenCode(MODULES::verify).doesNotThrowAnyException();
	}

	@Test
	void givenTheCore_thenItDependsOnlyOnTheJdkLombokAndTheDomain(){
		softly.thenCode(() -> noClasses().that().resideInAPackage("org.example.chitchat.core..").and().doNotHaveSimpleName("package-info")
				.should().dependOnClassesThat()
				.resideOutsideOfPackages("java..", "lombok..", "org.example.chitchat.core..", "org.example.chitchat.domain..")
				.check(CLASSES)).doesNotThrowAnyException();
	}

	@Test
	void givenTheDomain_thenItDependsOnlyOnTheJdk(){
		softly.thenCode(() -> noClasses().that().resideInAPackage("org.example.chitchat.domain..").and().doNotHaveSimpleName("package-info")
				.should().dependOnClassesThat().resideOutsideOfPackages("java..", "org.example.chitchat.domain..")
				.check(CLASSES)).doesNotThrowAnyException();
	}
}
