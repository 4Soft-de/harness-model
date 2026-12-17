/*-
 * ========================LICENSE_START=================================
 * Compatibility VEC 1.1.X To VEC 1.2.X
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
package com.foursoft.harness.compatibility.vec11to12;

import com.foursoft.harness.compatibility.vec11to12.util.InitializeFields;
import com.foursoft.harness.compatibility.vec11to12.util.Vec1XXReader;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Converting the same document twice gives the same document: the ids of the objects a conversion creates are
 * derived from the ids of the objects they belong to.
 */
class Vec11To12RepeatableConversionTest {

    private static final Pattern GENERATED_ID = Pattern.compile("id=\"new_");

    @Test
    void upgradeIsRepeatable() throws Exception {
        final String first = upgrade();

        assertThat(upgrade()).isEqualTo(first);
        assertThat(GENERATED_ID.matcher(first).find()).isFalse();
    }

    @Test
    void downgradeIsRepeatable() throws Exception {
        final String first = downgrade();

        assertThat(downgrade()).isEqualTo(first);
        assertThat(GENERATED_ID.matcher(first).find()).isFalse();
    }

    private String upgrade() throws Exception {
        try (final InputStream inputStream = TestFiles.getInputStream(TestFiles.OLD_BEETLE)) {
            final com.foursoft.harness.vec.v12x.VecContent upgraded = Vec1XXReader.createVec12x(inputStream,
                                                                                               "old beetle");
            InitializeFields.initializeFields(upgraded);
            return new com.foursoft.harness.vec.v12x.VecWriter().writeToString(upgraded);
        }
    }

    private String downgrade() throws Exception {
        try (final InputStream inputStream = TestFiles.getInputStream(TestFiles.WIRE_PROTECTION_12X)) {
            final com.foursoft.harness.vec.v113.VecContent downgraded = Vec1XXReader.createVec11x(inputStream,
                                                                                                 "wire protection");
            InitializeFields.initializeFields(downgraded);
            return new com.foursoft.harness.vec.v113.VecWriter().writeToString(downgraded);
        }
    }

}
