package org.example.chitchat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.Architectures;
import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.core.VerificationOptions;

import java.util.ArrayList;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

class ModularityTest{

	@Test
	void test() {
		ApplicationModules.of(ChitchatApplication.class).verify();
	}

}
