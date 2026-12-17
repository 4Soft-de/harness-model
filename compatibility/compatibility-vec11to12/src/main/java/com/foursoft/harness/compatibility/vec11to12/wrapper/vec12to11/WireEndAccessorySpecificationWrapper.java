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
package com.foursoft.harness.compatibility.vec11to12.wrapper.vec12to11;

import com.foursoft.harness.compatibility.core.Context;
import com.foursoft.harness.compatibility.core.wrapper.ReflectionBasedWrapper;
import com.foursoft.harness.compatibility.core.wrapper.Wraps;
import com.foursoft.harness.vec.v12x.VecContent;
import com.foursoft.harness.vec.v12x.VecDocumentVersion;
import com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification;
import com.foursoft.harness.vec.v12x.VecWireReceptionSpecification;

import java.lang.reflect.Method;

/**
 * Wrapper to wrap {@link com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification}
 * to {@link com.foursoft.harness.vec.v113.VecWireEndAccessorySpecification}.
 * <p>
 * VEC 1.1 contains the wire reception specification that VEC 1.2 references. Where it is written is decided by
 * {@link WireReceptionPlacement}: the accessory specification contains either the reception specification
 * itself or a copy with an id of its own.
 */
@Wraps(com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification.class)
public class WireEndAccessorySpecificationWrapper extends ReflectionBasedWrapper {

    private final WireReceptionPlacement placement = new WireReceptionPlacement();

    private Object wireReceptionSpecification;
    private boolean wireReceptionSpecificationSet;

    /**
     * Creates this wrapper.
     *
     * @param context Context of the wrapper.
     * @param target  Target object of the wrapper.
     */
    public WireEndAccessorySpecificationWrapper(final Context context, final Object target) {
        super(context, target);
    }

    @Override
    protected Object wrapObject(final Object obj, final Method method, final Object[] allArguments) throws Throwable {
        if ("getWireReceptionSpecification".equals(method.getName())) {
            if (!wireReceptionSpecificationSet) {
                wireReceptionSpecification = readWireReceptionSpecification(obj);
                wireReceptionSpecificationSet = true;
            }
            return wireReceptionSpecification;
        }
        if ("setWireReceptionSpecification".equals(method.getName())) {
            // The wrapped VEC 1.2 object takes a VEC 1.2 specification only, so the value is kept here.
            wireReceptionSpecification = allArguments[0];
            wireReceptionSpecificationSet = true;
            return null;
        }
        return super.wrapObject(obj, method, allArguments);
    }

    private Object readWireReceptionSpecification(final Object obj) {
        final VecWireEndAccessorySpecification accessory = (VecWireEndAccessorySpecification) getTarget();
        final VecWireReceptionSpecification reception = accessory.getWireReceptionSpecification();
        if (reception == null) {
            return null;
        }
        final Object original = getContext().getWrapperProxyFactory().createProxy(reception);
        // A contained copy of the accessory specification copies the reception specification itself.
        final boolean isCopy = getContext().getWrapperProxyFactory().createProxy(accessory) != obj;
        if (isCopy || placement.isWrittenInsideItsAccessory(reception, documentOf(accessory))) {
            return original;
        }
        final String ownXmlId = ((com.foursoft.harness.vec.v113.VecWireEndAccessorySpecification) obj).getXmlId();
        return getContext().getWrapperProxyFactory().createContainedCopy(reception,
                                                                       ownXmlId + "_" + reception.getXmlId());
    }

    private VecDocumentVersion documentOf(final VecWireEndAccessorySpecification accessory) {
        if (accessory.getParentDocumentVersion() != null || !(getContext().getContent() instanceof VecContent)) {
            return accessory.getParentDocumentVersion();
        }
        return ((VecContent) getContext().getContent()).getDocumentVersions().stream()
                .filter(documentVersion -> documentVersion.getSpecifications().stream()
                        .anyMatch(spec -> spec == accessory))
                .findFirst()
                .orElse(null);
    }

}
