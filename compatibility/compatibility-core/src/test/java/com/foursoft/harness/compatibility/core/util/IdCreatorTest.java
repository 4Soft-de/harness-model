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
package com.foursoft.harness.compatibility.core.util;

import com.foursoft.harness.compatibility.core.wrapper.fixture.copy.oldmodel.Part;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdCreatorTest {

    @Test
    void derivedIdIsTheIdOfTheOwnerWithTheSuffix() {
        assertThat(IdCreator.deriveXmlId(new Part("OWNER"), "CavityDimension")).isEqualTo("OWNER_CavityDimension");
    }

    @Test
    void ownerWithoutIdGetsAGeneratedOne() {
        // An xs:ID has to be an NCName, so a generated id starts with a letter.
        assertThat(IdCreator.deriveXmlId(new Part(), "CavityDimension"))
                .startsWith("new_CavityDimension_")
                .isNotEqualTo(IdCreator.deriveXmlId(new Part(), "CavityDimension"));
    }

    @Test
    void ownerWithoutIdAccessorIsRejected() {
        final Object owner = new Object();

        assertThatThrownBy(() -> IdCreator.deriveXmlId(owner, "CavityDimension"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("java.lang.Object");
    }

    @Test
    void generatedIdStartsWithALetter() {
        assertThat(IdCreator.generateXmlId(new Part())).startsWith("new_Part_");
    }

}
