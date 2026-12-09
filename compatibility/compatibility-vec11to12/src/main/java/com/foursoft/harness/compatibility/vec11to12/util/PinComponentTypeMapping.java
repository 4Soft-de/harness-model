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
package com.foursoft.harness.compatibility.vec11to12.util;

import com.foursoft.harness.vec.v113.VecPinComponentType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Maps the pin component types between VEC 1.1 and VEC 1.2.
 * <p>
 * VEC 1.2 split the literal "Power" into "PowerSupply" and "PowerDistribution" and renamed "Not connected" to
 * "NotConnected". The pin component type is an open enumeration in both versions, so any other value, including
 * one that neither version defines, is kept as it is.
 */
public final class PinComponentTypeMapping {

    private static final Logger LOGGER = LoggerFactory.getLogger(PinComponentTypeMapping.class);

    /**
     * @param type Pin component type of VEC 1.2, may be {@code null}.
     * @return The literal VEC 1.1 uses for it. Both power literals become "Power", as VEC 1.1 cannot tell a
     * supplying from a distributing pin.
     */
    public String toVec11(final String type) {
        final com.foursoft.harness.vec.v12x.VecPinComponentType literal =
                com.foursoft.harness.vec.v12x.VecPinComponentType.fromValue(type);
        if (literal == null) {
            return type;
        }
        return switch (literal) {
            case POWER_SUPPLY, POWER_DISTRIBUTION -> VecPinComponentType.POWER.value();
            case NOT_CONNECTED -> VecPinComponentType.NOT_CONNECTED.value();
            default -> type;
        };
    }

    /**
     * @param type Pin component type of VEC 1.1, may be {@code null}.
     * @return The literal VEC 1.2 uses for it. "Power" becomes "PowerSupply", the more common meaning, with a
     * warning, as VEC 1.1 does not say whether the pin supplies its own component or distributes power to others.
     */
    public String toVec12(final String type) {
        final VecPinComponentType literal = VecPinComponentType.fromValue(type);
        if (literal == null) {
            return type;
        }
        return switch (literal) {
            case POWER -> {
                final String powerSupply = com.foursoft.harness.vec.v12x.VecPinComponentType.POWER_SUPPLY.value();
                LOGGER.warn("Pin component type {} of VEC 1.1 does not distinguish supply from distribution, "
                                    + "it is converted to {}.", type, powerSupply);
                yield powerSupply;
            }
            case NOT_CONNECTED -> com.foursoft.harness.vec.v12x.VecPinComponentType.NOT_CONNECTED.value();
            default -> type;
        };
    }

}
