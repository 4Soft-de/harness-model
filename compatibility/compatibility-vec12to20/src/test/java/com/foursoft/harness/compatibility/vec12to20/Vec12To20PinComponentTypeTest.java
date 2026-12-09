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

import com.foursoft.harness.compatibility.core.CompatibilityContext;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VEC 2.x added the pin component type "PowerDistributionLimited", which VEC 1.2 does not know. Every other literal
 * is the same in both versions.
 */
class Vec12To20PinComponentTypeTest {

    private final CompatibilityContext context = new Vec12XTo20XCompatibilityWrapper().getContext();

    @ParameterizedTest
    @CsvSource({
            "PowerDistributionLimited, PowerDistribution",
            "powerdistributionlimited, PowerDistribution",
            "PowerDistribution, PowerDistribution",
            "PowerSupply, PowerSupply",
            "NotConnected, NotConnected",
            "Custom, Custom"
    })
    void downgradeReadsThePinComponentTypeWithTheLiteralOfVec12(final String vec2Type, final String vec12Type) {
        assertThat(downgrade(vec2Type).getPinComponentType()).isEqualTo(vec12Type);
    }

    @ParameterizedTest
    @EnumSource(com.foursoft.harness.vec.v2x.VecPinComponentType.class)
    void downgradeWritesEveryLiteralOfVec2AsALiteralOfVec12(
            final com.foursoft.harness.vec.v2x.VecPinComponentType vec2Type) {
        final com.foursoft.harness.vec.v12x.VecPinComponent downgraded = downgrade(vec2Type.value());

        // The generated enumeration holds exactly the literals the strict schema of VEC 1.2 accepts.
        assertThat(com.foursoft.harness.vec.v12x.VecPinComponentType.fromValue(downgraded.getPinComponentType()))
                .isNotNull();
    }

    @ParameterizedTest
    @EnumSource(com.foursoft.harness.vec.v12x.VecPinComponentType.class)
    void upgradeKeepsEveryLiteralOfVec12(final com.foursoft.harness.vec.v12x.VecPinComponentType vec12Type) {
        final com.foursoft.harness.vec.v12x.VecPinComponent source = new com.foursoft.harness.vec.v12x.VecPinComponent();
        source.setPinComponentType(vec12Type.value());

        final com.foursoft.harness.vec.v2x.VecPinComponent upgraded =
                context.getWrapperProxyFactory().createProxy(source);

        assertThat(upgraded.getPinComponentTypeLiteral())
                .extracting(com.foursoft.harness.vec.v2x.VecPinComponentTypeLiteral::value)
                .isEqualTo(vec12Type.value());
    }

    private com.foursoft.harness.vec.v12x.VecPinComponent downgrade(final String type) {
        final com.foursoft.harness.vec.v2x.VecPinComponent source = new com.foursoft.harness.vec.v2x.VecPinComponent();
        source.setPinComponentType(type);
        return context.getWrapperProxyFactory().createProxy(source);
    }

}
