/*-
 * ========================LICENSE_START=================================
 * KBL to VEC Converter
 * %%
 * Copyright (C) 2025 - 2026 4Soft GmbH
 * %%
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 * =========================LICENSE_END==================================
 */
package com.foursoft.harness.kbl2vec.transform.harness;

import com.foursoft.harness.kbl.v25.*;
import com.foursoft.harness.kbl2vec.core.TestConversionOrchestrator;
import com.foursoft.harness.vec.v2x.VecPartOccurrence;
import com.foursoft.harness.vec.v2x.VecPartVersion;
import com.foursoft.harness.vec.v2x.VecPartStructureContentType;
import com.foursoft.harness.vec.v2x.VecPartStructureSpecification;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HarnessPartStructureSpecificationTransformerTest {

    private final HarnessPartStructureSpecificationTransformer transformer =
            new HarnessPartStructureSpecificationTransformer();

    @Test
    void should_listModulesAndStandaloneControlledOccurrences_inBillOfMaterial() {
        // Given
        final KblWireProtectionOccurrence inModule = new KblWireProtectionOccurrence();
        final KblModule module = new KblModule();
        final KblModuleConfiguration moduleConfiguration = configuration(KblModuleConfigurationType.OPTION_CODE);
        moduleConfiguration.getControlledComponents().add(inModule);
        module.setModuleConfiguration(moduleConfiguration);

        final KblWireProtectionOccurrence optionCodeControlled = new KblWireProtectionOccurrence();
        final KblModuleConfiguration optionCode = configuration(KblModuleConfigurationType.OPTION_CODE);
        optionCode.getControlledComponents().addAll(List.of(
                optionCodeControlled,
                // Already listed in the module's bill of material.
                inModule,
                // Neither a part occurrence nor part of the bill of material of the harness.
                new KblConnection(),
                new KblSpecifiedConnectorOccurrence()));

        final KblAccessoryOccurrence moduleListControlled = new KblAccessoryOccurrence();
        final KblModuleConfiguration moduleList = configuration(KblModuleConfigurationType.MODULE_LIST);
        // Controlled by two configurations, listed once.
        moduleList.getControlledComponents().addAll(List.of(moduleListControlled, optionCodeControlled));

        final KblHarness source = new KblHarness();
        source.getModules().add(module);
        source.getModuleConfigurations().addAll(List.of(optionCode, moduleList));

        final VecPartOccurrence moduleOccurrence = new VecPartOccurrence();
        final VecPartOccurrence optionCodeOccurrence = new VecPartOccurrence();
        final VecPartOccurrence moduleListOccurrence = new VecPartOccurrence();
        final TestConversionOrchestrator orchestrator = new TestConversionOrchestrator()
                .addMockMapping(source, new VecPartVersion())
                .addMockMapping(module, moduleOccurrence)
                .addMockMapping(inModule, new VecPartOccurrence())
                .addMockMapping(optionCodeControlled, optionCodeOccurrence)
                .addMockMapping(moduleListControlled, moduleListOccurrence);

        // When
        final VecPartStructureSpecification result = orchestrator.transform(transformer, source);

        // Then
        assertThat(result).isNotNull()
                .returns(VecPartStructureContentType.HARNESS, VecPartStructureSpecification::getContentLiteral);
        assertThat(result.getInBillOfMaterial())
                .containsExactly(moduleOccurrence, optionCodeOccurrence, moduleListOccurrence);
    }

    private static KblModuleConfiguration configuration(final KblModuleConfigurationType type) {
        final KblModuleConfiguration configuration = new KblModuleConfiguration();
        configuration.setConfigurationType(type);
        return configuration;
    }

}
