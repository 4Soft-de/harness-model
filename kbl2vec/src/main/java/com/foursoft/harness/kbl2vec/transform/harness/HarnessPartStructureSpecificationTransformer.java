/*-
 * ========================LICENSE_START=================================
 * KBL to VEC Converter
 * %%
 * Copyright (C) 2025 4Soft GmbH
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

import com.foursoft.harness.kbl.v25.ConnectionOrOccurrence;
import com.foursoft.harness.kbl.v25.HasRelatedAssembly;
import com.foursoft.harness.kbl.v25.KblHarness;
import com.foursoft.harness.kbl.v25.KblModule;
import com.foursoft.harness.kbl.v25.KblModuleConfiguration;
import com.foursoft.harness.kbl2vec.core.Query;
import com.foursoft.harness.kbl2vec.core.TransformationContext;
import com.foursoft.harness.kbl2vec.core.TransformationResult;
import com.foursoft.harness.kbl2vec.core.Transformer;
import com.foursoft.harness.vec.v2x.VecPartOccurrence;
import com.foursoft.harness.vec.v2x.VecPartStructureContentType;
import com.foursoft.harness.vec.v2x.VecPartStructureSpecification;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.foursoft.harness.kbl2vec.transform.Fragments.commonSpecificationAttributes;
import static com.foursoft.harness.kbl2vec.transform.Queries.partOccurrences;

public class HarnessPartStructureSpecificationTransformer implements
        Transformer<KblHarness, VecPartStructureSpecification> {

    @Override
    public TransformationResult<VecPartStructureSpecification> transform(final TransformationContext context,
                                                                         final KblHarness source) {
        final VecPartStructureSpecification element = new VecPartStructureSpecification();
        element.setContentLiteral(VecPartStructureContentType.HARNESS);

        return TransformationResult.from(element)
                .withFragment(commonSpecificationAttributes(source))
                .withLinker(source::getModules, VecPartOccurrence.class,
                            VecPartStructureSpecification::getInBillOfMaterial)
                .withLinker(standaloneControlledOccurrences(source), VecPartOccurrence.class,
                            VecPartStructureSpecification::getInBillOfMaterial)
                .build();
    }

    /**
     * The occurrences with their own control information: the controlled components of the configurations
     * directly below the harness (option code as well as module list), which are controlled the same way as a
     * module and therefore belong into the harness' bill of material next to the modules.
     * <p>
     * Excluded are {@link com.foursoft.harness.kbl.v25.KblConnection Connections}, the instantiated subcomponents
     * of assemblies ({@code Specified_..._occurrence}, only the assembly occurrence is part of the bill of
     * material), and occurrences that are part of a module, they are listed in the module's bill of material.
     * Occurrences without any control information are not added.
     */
    Query<ConnectionOrOccurrence> standaloneControlledOccurrences(final KblHarness source) {
        return () -> {
            final Set<ConnectionOrOccurrence> inModules = source.getModules().stream()
                    .map(KblModule::getModuleConfiguration)
                    .filter(Objects::nonNull)
                    .flatMap(c -> c.getControlledComponents().stream())
                    .collect(Collectors.toSet());

            return source.getModuleConfigurations().stream()
                    .map(KblModuleConfiguration::getControlledComponents)
                    .flatMap(components -> partOccurrences(components).stream())
                    .filter(c -> !(c instanceof HasRelatedAssembly))
                    .filter(c -> !inModules.contains(c))
                    .distinct()
                    .toList();
        };
    }
}
