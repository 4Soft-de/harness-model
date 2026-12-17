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

import com.foursoft.harness.vec.v12x.VecDocumentVersion;
import com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification;
import com.foursoft.harness.vec.v12x.VecWireReceptionSpecification;

/**
 * Decides where the downgrade writes a wire reception specification.
 * <p>
 * VEC 1.2 references the wire reception specification of a wire end accessory specification, VEC 1.1 contains
 * it there. Several accessory specifications may reference the same reception specification, also from another
 * document, while an xs:ID may occur only once. So a reception specification is written inside its accessory
 * specification, and left out of its document, only if exactly one accessory specification references it and
 * that one is in the same document. Otherwise it stays in its document, and every accessory specification
 * contains a copy with an id of its own.
 */
final class WireReceptionPlacement {

    /**
     * @param reception Wire reception specification, not {@code null}.
     * @param document  Document version the reception specification may be listed in, may be {@code null}.
     * @return Whether the reception specification is written inside the one accessory specification of the
     * given document that references it, instead of in the document.
     */
    boolean isWrittenInsideItsAccessory(final VecWireReceptionSpecification reception,
                                        final VecDocumentVersion document) {
        if (document == null || document.getSpecifications().stream().noneMatch(spec -> spec == reception)) {
            return false;
        }
        final long referencingInDocument = document.getSpecifications().stream()
                .filter(VecWireEndAccessorySpecification.class::isInstance)
                .map(VecWireEndAccessorySpecification.class::cast)
                .filter(accessory -> accessory.getWireReceptionSpecification() == reception)
                .count();
        // The back references also know the accessory specifications of other documents. They are filled when
        // the model is read from a file, and empty for a model built in code.
        return referencingInDocument == 1 && reception.getRefWireEndAccessorySpecification().size() <= 1;
    }

}
