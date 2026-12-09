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
package com.foursoft.harness.compatibility.vec12to20.wrapper.vec20to12;

import com.foursoft.harness.compatibility.core.CompatibilityContext;
import com.foursoft.harness.compatibility.core.wrapper.ReflectionBasedWrapper;
import com.foursoft.harness.compatibility.core.wrapper.Wraps;
import com.foursoft.harness.vec.v2x.VecPinComponent;
import com.foursoft.harness.vec.v2x.VecPinComponentType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

/**
 * Wrapper to wrap {@link VecPinComponent}
 * to {@link com.foursoft.harness.vec.v12x.VecPinComponent}.
 * <p>
 * VEC 2.x added the pin component type "PowerDistributionLimited", a power distributing pin that is fused or
 * otherwise limited. VEC 1.2 reads it as "PowerDistribution", which leaves open whether the pin is limited. Every
 * other value is kept, as the pin component type is an open enumeration.
 */
@Wraps(VecPinComponent.class)
public class PinComponentWrapper extends ReflectionBasedWrapper {

    private static final Logger LOGGER = LoggerFactory.getLogger(PinComponentWrapper.class);

    /**
     * Creates this wrapper.
     *
     * @param context Context of the wrapper.
     * @param target  Target object of the wrapper.
     */
    public PinComponentWrapper(final CompatibilityContext context, final Object target) {
        super(context, target);
    }

    @Override
    protected Object wrapObject(final Object obj, final Method method, final Object[] allArguments) throws Throwable {
        if ("getPinComponentType".equals(method.getName())) {
            return getResultObject("getPinComponentType", String.class)
                    .map(this::toVec12)
                    .orElse(null);
        }
        return super.wrapObject(obj, method, allArguments);
    }

    private String toVec12(final String type) {
        if (VecPinComponentType.fromValue(type) != VecPinComponentType.POWER_DISTRIBUTION_LIMITED) {
            return type;
        }
        final String powerDistribution = VecPinComponentType.POWER_DISTRIBUTION.value();
        LOGGER.debug("Pin component type {} does not exist in VEC 1.2, it is converted to {}.", type,
                     powerDistribution);
        return powerDistribution;
    }

}
