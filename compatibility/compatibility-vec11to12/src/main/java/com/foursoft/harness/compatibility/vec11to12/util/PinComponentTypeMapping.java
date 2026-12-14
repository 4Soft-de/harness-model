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
import com.foursoft.harness.vec.v113.VecSignalDirection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;

/**
 * Maps the pin component types between VEC 1.1 and VEC 1.2.
 * <p>
 * VEC 1.2 split the literal "Power" into "PowerSupply" and "PowerDistribution" and renamed "Not connected" to
 * "NotConnected". The pin component type is an open enumeration in both versions, so any other value, including
 * one that neither version defines, is kept as it is.
 * <p>
 * The power literals of VEC 1.2 are kept in VEC 1.1 instead of being merged into "Power". VEC 1.1 accepts them
 * as values of its open enumeration, and only they keep supply and distribution apart: a distributing pin may have
 * the signal direction "In" as well, so a reader that upgrades "Power" again could not tell it from a supplying one.
 */
public final class PinComponentTypeMapping {

    private static final Logger LOGGER = LoggerFactory.getLogger(PinComponentTypeMapping.class);

    /**
     * @param type Pin component type of VEC 1.2, may be {@code null}.
     * @return The literal VEC 1.1 uses for it, or the given value if VEC 1.1 has no literal of the same meaning.
     */
    public String toVec11(final String type) {
        return com.foursoft.harness.vec.v12x.VecPinComponentType.fromValue(type)
                == com.foursoft.harness.vec.v12x.VecPinComponentType.NOT_CONNECTED
                ? VecPinComponentType.NOT_CONNECTED.value()
                : type;
    }

    /**
     * Maps a pin component type of VEC 1.1 to VEC 1.2. "Power" is resolved by the signal directions of the
     * behaviours of the pin: a "PowerSupply" pin always has the direction "In", so a pin with a behaviour in another
     * direction becomes "PowerDistribution", and a pin whose behaviours are all "In" becomes "PowerSupply". A pin
     * without any direction becomes "PowerSupply" with a warning, as nothing tells supply from distribution.
     *
     * @param type             Pin component type of VEC 1.1, may be {@code null}.
     * @param signalDirections Signal directions of the behaviours of the pin, as their literals ("In", "Out",
     *                         "InOut"), not {@code null}; a behaviour without direction is left out.
     * @return The literal VEC 1.2 uses for it.
     */
    public String toVec12(final String type, final Collection<String> signalDirections) {
        final VecPinComponentType literal = VecPinComponentType.fromValue(type);
        if (literal == null) {
            return type;
        }
        return switch (literal) {
            case POWER -> powerToVec12(type, signalDirections);
            case NOT_CONNECTED -> com.foursoft.harness.vec.v12x.VecPinComponentType.NOT_CONNECTED.value();
            default -> type;
        };
    }

    private String powerToVec12(final String type, final Collection<String> signalDirections) {
        if (signalDirections.isEmpty()) {
            final String powerSupply = com.foursoft.harness.vec.v12x.VecPinComponentType.POWER_SUPPLY.value();
            LOGGER.warn("Pin component type {} of VEC 1.1 does not distinguish supply from distribution and the pin "
                                + "has no signal direction, it is converted to {}.", type, powerSupply);
            return powerSupply;
        }
        final boolean onlyIn = signalDirections.stream().allMatch(VecSignalDirection.IN.value()::equalsIgnoreCase);
        final com.foursoft.harness.vec.v12x.VecPinComponentType vec12Type = onlyIn
                ? com.foursoft.harness.vec.v12x.VecPinComponentType.POWER_SUPPLY
                : com.foursoft.harness.vec.v12x.VecPinComponentType.POWER_DISTRIBUTION;
        LOGGER.debug("Pin component type {} with the signal directions {} is converted to {}.", type,
                     signalDirections, vec12Type.value());
        return vec12Type.value();
    }

}
