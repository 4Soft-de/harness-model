/*-
 * ========================LICENSE_START=================================
 * Compatibility VEC 1.2.X To VEC 2.0.X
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
package com.foursoft.harness.compatibility.vec12to20;

import com.foursoft.harness.compatibility.vec12to20.util.InitializeFields;
import com.foursoft.harness.compatibility.vec12to20.util.Vec20XReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Converting the same document twice gives the same document: the ids of the objects a conversion creates are
 * derived from the ids of the objects they belong to.
 */
class Vec12To20RepeatableConversionTest {

    @ParameterizedTest
    @ValueSource(strings = {TestFiles.PART_MASTER_V122, TestFiles.OLD_BEETLE_V12X})
    void upgradeIsRepeatable(final String file) throws Exception {
        final String first = upgrade(file);

        assertThat(upgrade(file))
                .isEqualTo(first)
                .doesNotContain("id=\"new_");
    }

    @Test
    void createdObjectsAreNamedAfterTheirOwner() throws Exception {
        assertThat(upgrade(TestFiles.PART_MASTER_V122))
                .contains("_PreferredUseCase\"");
    }

    private String upgrade(final String file) throws Exception {
        try (final InputStream inputStream = TestFiles.getInputStream(file)) {
            final com.foursoft.harness.vec.v2x.VecContent upgraded = Vec20XReader.createVec20x(inputStream, file);
            InitializeFields.initializeFields(upgraded);
            return new com.foursoft.harness.vec.v2x.VecWriter().writeToString(upgraded);
        }
    }

}
