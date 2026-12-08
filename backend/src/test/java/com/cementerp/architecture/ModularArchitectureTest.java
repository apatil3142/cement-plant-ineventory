package com.cementerp.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.cementerp", importOptions = ImportOption.DoNotIncludeTests.class)
class ModularArchitectureTest {

    @ArchTest
    static final ArchRule controllers_should_not_depend_on_repositories = noClasses()
            .that().resideInAPackage("..controller..")
            .should().dependOnClassesThat().resideInAPackage("..repository..");

    @ArchTest
    static final ArchRule entities_should_not_depend_on_services_or_controllers = noClasses()
            .that().resideInAPackage("..entity..")
            .should().dependOnClassesThat().resideInAnyPackage("..service..", "..controller..", "..dto..");

    @ArchTest
    static final ArchRule catalog_should_not_access_rawmaterial_repositories = noClasses()
            .that().resideInAPackage("com.cementerp.catalog..")
            .should().dependOnClassesThat().resideInAPackage("com.cementerp.rawmaterial.repository..");

    @ArchTest
    static final ArchRule mold_should_not_access_catalog_or_production = noClasses()
            .that().resideInAPackage("com.cementerp.mold..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.cementerp.catalog.repository..",
                    "com.cementerp.production..");

    @ArchTest
    static final ArchRule production_should_not_access_other_module_repositories = noClasses()
            .that().resideInAPackage("com.cementerp.production..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.cementerp.catalog.repository..",
                    "com.cementerp.mold.repository..",
                    "com.cementerp.rawmaterial.repository..",
                    "com.cementerp.inventory.repository..");

    @ArchTest
    static final ArchRule sales_should_not_access_inventory_or_catalog_repositories = noClasses()
            .that().resideInAPackage("com.cementerp.sales..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.cementerp.inventory.repository..",
                    "com.cementerp.catalog.repository..");

    @ArchTest
    static final ArchRule common_module_should_not_depend_on_domain_modules = noClasses()
            .that().resideInAPackage("com.cementerp.common..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.cementerp.auth..",
                    "com.cementerp.catalog..",
                    "com.cementerp.mold..",
                    "com.cementerp.rawmaterial..",
                    "com.cementerp.production..",
                    "com.cementerp.inventory..",
                    "com.cementerp.sales..",
                    "com.cementerp.reporting..");
}
