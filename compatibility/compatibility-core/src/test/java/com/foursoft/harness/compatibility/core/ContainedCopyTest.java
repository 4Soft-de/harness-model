/*-
 * ========================LICENSE_START=================================
 * Compatibility Core
 * %%
 * Copyright (C) 2020 - 2026 4Soft GmbH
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
package com.foursoft.harness.compatibility.core;

import com.foursoft.harness.compatibility.core.mapping.NameBasedClassMapper;
import com.foursoft.harness.compatibility.core.wrapper.fixture.copy.oldmodel.Holder;
import com.foursoft.harness.compatibility.core.wrapper.fixture.copy.oldmodel.Part;
import com.foursoft.harness.compatibility.core.wrapper.fixture.copy.oldmodel.Unnamed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A contained copy of a proxy, for an object that one version of a model references and the other contains.
 */
class ContainedCopyTest {

    private static final String SOURCE = "com.foursoft.harness.compatibility.core.wrapper.fixture.copy.oldmodel";
    private static final String TARGET = "com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel";

    private final WrapperProxyFactory factory = new CompatibilityContext.CompatibilityContextBuilder()
            .withClassMapper(new CopyClassMapper())
            .build()
            .getWrapperProxyFactory();

    private final Holder source = new Holder();
    private final Part reference = new Part("REFERENCE");

    @BeforeEach
    void fillSource() {
        final Part part = new Part("PART");
        part.setSubPart(new Part("SUB"));
        source.setXmlId("HOLDER");
        source.setName("holder");
        source.setPart(part);
        source.getParts().add(new Part("FIRST"));
        source.getParts().add(new Part("SECOND"));
        source.setReference(reference);
        source.setUnnamed(new Unnamed());
        source.getUnnamed().setText("text");
    }

    @Test
    void copyHasItsOwnIdAndTheValuesOfTheObject() {
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder copy =
                factory.createContainedCopy(source, "COPY");

        assertThat(copy)
                .returns("COPY", com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder::getXmlId)
                .returns("holder", com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder::getName);
    }

    @Test
    void containedObjectsAreCopiedWithIdsDerivedFromTheCopy() {
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder copy =
                factory.createContainedCopy(source, "COPY");

        assertThat(copy.getPart().getXmlId()).isEqualTo("COPY_PART");
        assertThat(copy.getPart().getSubPart().getXmlId()).isEqualTo("COPY_PART_SUB");
        assertThat(copy.getParts())
                .extracting(com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Part::getXmlId)
                .containsExactly("COPY_FIRST", "COPY_SECOND");
        assertThat(copy.getUnnamed())
                .isNotSameAs(original().getUnnamed())
                .returns("text", com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Unnamed::getText);
    }

    @Test
    void referencedObjectIsTheObjectOfTheModel() {
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder copy =
                factory.createContainedCopy(source, "COPY");

        assertThat(copy.getReference())
                .isSameAs(factory.createProxy(reference))
                .returns("REFERENCE", com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Part::getXmlId);
    }

    @Test
    void everyCopyIsANewObjectAndLeavesTheOriginalUntouched() {
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder first =
                factory.createContainedCopy(source, "FIRST_COPY");
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder second =
                factory.createContainedCopy(source, "SECOND_COPY");

        first.setXmlId("RENAMED");
        first.setPart(null);

        assertThat(first)
                .isNotSameAs(second)
                .returns("RENAMED", com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder::getXmlId)
                .returns(null, com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder::getPart);
        assertThat(second.getPart().getXmlId()).isEqualTo("SECOND_COPY_PART");
        assertThat(original())
                .returns("HOLDER", com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder::getXmlId)
                .extracting(holder -> holder.getPart().getXmlId())
                .isEqualTo("PART");
    }

    @Test
    void booleanSetOnTheCopyIsReadBackFromTheCopy() {
        source.setActive(true);
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder copy =
                factory.createContainedCopy(source, "COPY");

        copy.setActive(false);

        // The getter of a boolean property starts with "is", its setter with "set".
        assertThat(copy.isActive()).isFalse();
        assertThat(source.isActive()).isTrue();
    }

    @Test
    void referenceSetOnTheCopyLeavesTheOriginalUntouched() {
        source.getReferences().add(reference);
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Part other =
                factory.createProxy(new Part("OTHER"));
        final com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder copy =
                factory.createContainedCopy(source, "COPY");

        copy.setReference(other);
        copy.getReferences().add(other);

        assertThat(copy.getReference()).isSameAs(other);
        assertThat(copy.getReferences())
                .extracting(com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Part::getXmlId)
                .containsExactly("REFERENCE", "OTHER");
        assertThat(source.getReference()).isSameAs(reference);
        assertThat(source.getReferences()).containsExactly(reference);
    }

    @Test
    void copyIsAnObjectOfTheFactoryAndAValueIsNot() {
        final Object copy = factory.createContainedCopy(source, "COPY");

        assertThat(factory.getTarget(copy)).isSameAs(source);
        assertThat(factory.getTarget("holder")).isNull();
    }

    private com.foursoft.harness.compatibility.core.wrapper.fixture.copy.newmodel.Holder original() {
        return factory.createProxy(source);
    }

    private static final class CopyClassMapper extends NameBasedClassMapper {

        CopyClassMapper() {
            super(SOURCE, TARGET);
        }

    }

}
