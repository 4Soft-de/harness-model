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

import com.foursoft.harness.compatibility.core.CompatibilityContext;
import com.foursoft.harness.compatibility.vec11to12.util.InitializeFields;
import com.foursoft.harness.vec.v113.VecDocumentVersion;
import com.foursoft.harness.vec.v113.VecSpecification;
import com.foursoft.harness.vec.v113.VecWireEndAccessoryRole;
import com.foursoft.harness.vec.v113.VecWireEndAccessorySpecification;
import com.foursoft.harness.vec.v113.VecWireReceptionSpecification;
import com.foursoft.harness.vec.v12x.VecCompositionSpecification;
import com.foursoft.harness.vec.v12x.VecContent;
import com.foursoft.harness.vec.v12x.VecPartOccurrence;
import com.foursoft.harness.vec.v12x.VecValueRange;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VEC 1.1 contains the wire end accessory specification in its role and the wire reception specification in
 * its accessory specification, where VEC 1.2 references them. An xs:ID may still occur only once.
 */
class Vec12To11ContainedSpecificationsTest {

    private static final Pattern XML_ID = Pattern.compile("\\bid=\"([^\"]+)\"");

    private final CompatibilityContext downgrade = new Vec11XTo12XCompatibilityWrapper().getContext();

    @Test
    void receptionSpecificationOfOneAccessoryOfTheSameDocumentIsWrittenInsideIt() {
        final com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception = reception("WRS");
        final com.foursoft.harness.vec.v12x.VecDocumentVersion document =
                document("SEAL", accessory("WEAS", reception), reception);

        final VecDocumentVersion downgraded = proxy(document);

        assertThat(downgraded.getSpecifications())
                .singleElement()
                .isInstanceOfSatisfying(VecWireEndAccessorySpecification.class, accessory -> assertThat(
                        accessory.getWireReceptionSpecification().getXmlId()).isEqualTo("WRS"));
    }

    @Test
    void sharedReceptionSpecificationStaysInItsDocumentAndEveryAccessoryContainsACopy() {
        final com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception = reception("WRS");
        final com.foursoft.harness.vec.v12x.VecDocumentVersion document =
                document("SEALS", accessory("WEAS_A", reception), accessory("WEAS_B", reception), reception);

        final VecDocumentVersion downgraded = proxy(document);

        assertThat(downgraded.getSpecifications())
                .extracting(VecSpecification::getXmlId)
                .containsExactly("WEAS_A", "WEAS_B", "WRS");
        assertThat(downgraded.getSpecificationsWithType(VecWireEndAccessorySpecification.class))
                .extracting(VecWireEndAccessorySpecification::getWireReceptionSpecification)
                .allSatisfy(copy -> assertThat(copy.getIdentification()).isEqualTo("WRS"))
                // The copy and what it contains get ids derived from the accessory specification.
                .extracting(VecWireReceptionSpecification::getXmlId,
                            copy -> copy.getCoreCrossSectionArea().getXmlId())
                .containsExactly(tuple("WEAS_A_WRS", "WEAS_A_WRS_WRS_area"),
                                 tuple("WEAS_B_WRS", "WEAS_B_WRS_WRS_area"));
    }

    @Test
    void receptionSpecificationOfAnotherDocumentIsCopied() {
        final com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception = reception("WRS");
        final com.foursoft.harness.vec.v12x.VecDocumentVersion receptionDocument = document("TERMINAL", reception);
        final com.foursoft.harness.vec.v12x.VecDocumentVersion accessoryDocument =
                document("SEAL", accessory("WEAS", reception));

        final VecDocumentVersion downgradedReceptionDocument = proxy(receptionDocument);
        final VecDocumentVersion downgradedAccessoryDocument = proxy(accessoryDocument);

        assertThat(downgradedReceptionDocument.getSpecifications())
                .extracting(VecSpecification::getXmlId)
                .containsExactly("WRS");
        assertThat(downgradedAccessoryDocument.getSpecificationWithType(VecWireEndAccessorySpecification.class))
                .hasValueSatisfying(accessory -> assertThat(accessory.getWireReceptionSpecification().getXmlId())
                        .isEqualTo("WEAS_WRS"));
    }

    @Test
    void everyRoleContainsACopyOfItsAccessorySpecification() {
        final com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception = reception("WRS");
        final com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification accessory =
                accessory("WEAS", reception);
        document("SEAL", accessory, reception);

        final VecWireEndAccessoryRole first = proxy(role("ROLE_1", accessory));
        final VecWireEndAccessoryRole second = proxy(role("ROLE_2", accessory));

        assertThat(List.of(first, second))
                .extracting(VecWireEndAccessoryRole::getWireEndAccessorySpecification)
                .allSatisfy(copy -> assertThat(copy.getIdentification()).isEqualTo("WEAS"))
                .extracting(VecWireEndAccessorySpecification::getXmlId,
                            copy -> copy.getWireReceptionSpecification().getXmlId())
                .containsExactly(tuple("ROLE_1_WEAS", "ROLE_1_WEAS_WRS"),
                                 tuple("ROLE_2_WEAS", "ROLE_2_WEAS_WRS"));
    }

    @Test
    void noXmlIdIsWrittenTwice() {
        final com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception = reception("WRS");
        final com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification first = accessory("WEAS_A", reception);
        final com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification second =
                accessory("WEAS_B", reception);
        final VecPartOccurrence occurrence = new VecPartOccurrence();
        occurrence.setXmlId("OCCURRENCE");
        occurrence.getRoles().add(role("ROLE_1", first));
        occurrence.getRoles().add(role("ROLE_2", first));
        occurrence.getRoles().add(role("ROLE_3", second));
        final VecCompositionSpecification composition = new VecCompositionSpecification();
        composition.setXmlId("COMPOSITION");
        composition.getComponents().add(occurrence);
        final VecContent content = new VecContent();
        content.setXmlId("CONTENT");
        content.setVecVersion("1.2.2");
        content.getDocumentVersions().add(document("SEALS", first, second, reception));
        content.getDocumentVersions().add(document("HARNESS", composition));
        downgrade.setContent(content);

        final com.foursoft.harness.vec.v113.VecContent downgraded = proxy(content);
        InitializeFields.initializeFields(downgraded);
        final String xml = new com.foursoft.harness.vec.v113.VecWriter().writeToString(downgraded);

        assertThat(xmlIds(xml))
                .containsOnlyOnceElementsOf(xmlIds(xml).stream().distinct().toList())
                .contains("WRS", "WEAS_A_WRS", "ROLE_1_WEAS_A", "ROLE_1_WEAS_A_WRS", "ROLE_3_WEAS_B_WRS_WRS_area");
    }

    private List<String> xmlIds(final String xml) {
        final Matcher matcher = XML_ID.matcher(xml);
        return matcher.results().map(result -> result.group(1)).toList();
    }

    private org.assertj.core.groups.Tuple tuple(final Object... values) {
        return org.assertj.core.groups.Tuple.tuple(values);
    }

    private <T> T proxy(final Object source) {
        return downgrade.getWrapperProxyFactory().createProxy(source);
    }

    private com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception(final String id) {
        final VecValueRange area = new VecValueRange();
        area.setXmlId(id + "_area");
        area.setMinimum(0.35);
        area.setMaximum(0.5);
        final com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception =
                new com.foursoft.harness.vec.v12x.VecWireReceptionSpecification();
        reception.setXmlId(id);
        reception.setIdentification(id);
        reception.setCoreCrossSectionArea(area);
        return reception;
    }

    private com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification accessory(
            final String id, final com.foursoft.harness.vec.v12x.VecWireReceptionSpecification reception) {
        final com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification accessory =
                new com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification();
        accessory.setXmlId(id);
        accessory.setIdentification(id);
        accessory.setWireReceptionSpecification(reception);
        return accessory;
    }

    private com.foursoft.harness.vec.v12x.VecWireEndAccessoryRole role(
            final String id, final com.foursoft.harness.vec.v12x.VecWireEndAccessorySpecification accessory) {
        final com.foursoft.harness.vec.v12x.VecWireEndAccessoryRole role =
                new com.foursoft.harness.vec.v12x.VecWireEndAccessoryRole();
        role.setXmlId(id);
        role.setIdentification(id);
        role.setWireEndAccessorySpecification(accessory);
        return role;
    }

    private com.foursoft.harness.vec.v12x.VecDocumentVersion document(
            final String id, final com.foursoft.harness.vec.v12x.VecSpecification... specifications) {
        final com.foursoft.harness.vec.v12x.VecDocumentVersion document =
                new com.foursoft.harness.vec.v12x.VecDocumentVersion();
        document.setXmlId(id);
        document.setDocumentNumber(id);
        for (final com.foursoft.harness.vec.v12x.VecSpecification specification : specifications) {
            document.getSpecifications().add(specification);
            specification.setParentDocumentVersion(document);
        }
        return document;
    }

}
