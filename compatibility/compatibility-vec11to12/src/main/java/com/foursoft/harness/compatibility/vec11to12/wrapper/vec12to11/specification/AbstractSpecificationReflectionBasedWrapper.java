/*-
 * ========================LICENSE_START=================================
 * Compatibility VEC 1.1.X To VEC 1.2.X
 * %%
 * Copyright (C) 2020 - 2023 4Soft GmbH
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
package com.foursoft.harness.compatibility.vec11to12.wrapper.vec12to11.specification;

import com.foursoft.harness.compatibility.core.Context;
import com.foursoft.harness.compatibility.core.util.IdCreator;
import com.foursoft.harness.compatibility.core.wrapper.ReflectionBasedWrapper;
import com.foursoft.harness.vec.common.util.StreamUtils;
import com.foursoft.harness.vec.v113.VecSealingClass;
import com.foursoft.harness.vec.v12x.*;
import com.foursoft.harness.vec.v12x.predicates.VecPredicates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Abstract class for Specification wrapper.
 */
public abstract class AbstractSpecificationReflectionBasedWrapper extends ReflectionBasedWrapper {

    protected static final String GET_SEALING_CLASSES = "getSealingClasses";

    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractSpecificationReflectionBasedWrapper.class);

    /**
     * The robustness class a sealing class of VEC 1.1 is written with. VEC 1.2 has no literal for it.
     */
    private static final String SEALING_CLASS = "SealingClass";

    private List<VecSealingClass> sealingClasses;

    protected AbstractSpecificationReflectionBasedWrapper(final Context context,
                                                          final Object target) {
        super(context, target);
    }

    protected VecGeneralTechnicalPartSpecification getGeneralTechnicalPartSpecification() {
        final VecDocumentVersion parentDocumentVersion = getParentDocumentVersion();
        if (parentDocumentVersion == null) {
            LOGGER.debug("There was no parent document version found!");
            return null;
        }
        return parentDocumentVersion.getSpecifications().stream()
                .filter(VecGeneralTechnicalPartSpecification.class::isInstance)
                .map(VecGeneralTechnicalPartSpecification.class::cast)
                .collect(StreamUtils.findOneOrNone())
                .orElse(null);
    }

    protected List<VecSealingClass> getSealingClasses() {
        // Created once, so that repeated calls return the same, modifiable list.
        if (sealingClasses == null) {
            final VecGeneralTechnicalPartSpecification gtps = getGeneralTechnicalPartSpecification();
            if (gtps == null) {
                LOGGER.debug("There was no VecGeneralTechnicalPartSpecification found!");
                sealingClasses = new ArrayList<>();
            } else {
                sealingClasses = robustnessPropertiesOfClass(gtps, SEALING_CLASS).stream()
                        .map(this::createVecSealingClass)
                        .collect(Collectors.toCollection(ArrayList::new));
            }
        }
        return sealingClasses;
    }

    /**
     * Returns the robustness properties of a class that VEC 1.1 holds in a class of its own, e.g. the sealing
     * class. VEC 1.2 names the influence in the class and the level in the class key.
     * <p>
     * VEC 1.1 can only state that a part has a level of robustness, and requires the level. So an entry that
     * states that the part is not robust, or that has no level, is skipped with a warning.
     *
     * @param gtps  General technical part specification of the part, not {@code null}.
     * @param clazz Robustness class, compared ignoring the case.
     * @return The entries of the class that VEC 1.1 can hold.
     */
    protected List<VecRobustnessProperties> robustnessPropertiesOfClass(
            final VecGeneralTechnicalPartSpecification gtps, final String clazz) {
        final List<VecRobustnessProperties> result = new ArrayList<>();
        for (final VecRobustnessProperties properties : gtps.getRobustnessProperties()) {
            if (!clazz.equalsIgnoreCase(properties.getClazz())) {
                continue;
            }
            if (!properties.isHasRobustness()) {
                LOGGER.warn("Robustness properties {} state that the part has no {}, which VEC 1.1 cannot "
                                    + "express. They are skipped.", properties.getXmlId(), clazz);
            } else if (properties.getClassKey() == null) {
                LOGGER.warn("Robustness properties {} of class {} have no class key, which VEC 1.1 requires. "
                                    + "They are skipped.", properties.getXmlId(), clazz);
            } else {
                result.add(properties);
            }
        }
        return result;
    }

    /**
     * Derives the xs:ID of a robustness class of VEC 1.1 that this specification builds from robustness
     * properties of VEC 1.2. Every specification of a document reads the robustness properties of the same
     * general technical part specification, so the id is derived from this specification as well as from the
     * properties, which keeps it unique within the document.
     *
     * @param properties Robustness properties the class is built from, not {@code null}.
     * @param suffix     Name of the VEC 1.1 class, e.g. "SealingClass".
     * @return The xs:ID of the class.
     */
    protected String robustnessClassXmlId(final VecRobustnessProperties properties, final String suffix) {
        final String propertiesXmlId = properties.getXmlId();
        return IdCreator.deriveXmlId(getTarget(),
                                     propertiesXmlId == null ? suffix : propertiesXmlId + "_" + suffix);
    }

    private VecSealingClass createVecSealingClass(final VecRobustnessProperties c) {
        final VecSealingClass sealingClass = new VecSealingClass();
        sealingClass.setXmlId(robustnessClassXmlId(c, "SealingClass"));
        sealingClass.setClassKey(c.getClassKey());
        sealingClass.setClazz(c.getClazz());
        sealingClass.setClassReferenceSystem(c.getClassReferenceSystem());
        return sealingClass;
    }

    private VecDocumentVersion getParentDocumentVersion() {
        final VecSpecification targetSpecification = (VecSpecification) getTarget();
        if (targetSpecification.getParentDocumentVersion() != null) {
            return targetSpecification.getParentDocumentVersion();
        } else if (getContext().getContent() == null) {
            // A specification which is not part of a document, and no content to search it in.
            return null;
        } else {
            return ((VecContent) getContext().getContent()).getDocumentVersions().stream()
                    .filter(VecPredicates.partMasterDocument())
                    .filter(c -> c.getSpecifications().contains(targetSpecification))
                    .collect(StreamUtils.findOneOrNone())
                    .orElse(null);
        }
    }

}
