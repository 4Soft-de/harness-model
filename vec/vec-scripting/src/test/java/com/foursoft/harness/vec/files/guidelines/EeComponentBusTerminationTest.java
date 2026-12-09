/*-
 * ========================LICENSE_START=================================
 * VEC 2.x Scripting API (Experimental)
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
package com.foursoft.harness.vec.files.guidelines;

import com.foursoft.harness.vec.files.TestUtils;
import com.foursoft.harness.vec.scripting.VecSession;
import com.foursoft.harness.vec.scripting.eecomponents.EEComponentRoleBuilder;
import com.foursoft.harness.vec.v2x.VecPrimaryPartType;
import com.foursoft.harness.vec.v2x.validation.VecValidation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;

class EeComponentBusTerminationTest {

    @Test
    void create_ee_component_with_bus_termination() {
        final VecSession session = new VecSession();

        // @formatter:off
        session.component("ECU-CAN", "DRAW-ECU-CAN", VecPrimaryPartType.EE_COMPONENT, comp -> comp
            .addGeneralTechnicalPart()
            .addSchematic(schematic -> schematic
                  .addComponentNode("ECU-CAN", node -> node
                          .addPort("A","1","CAN-High")
                          .addPort("A","2","CAN-Low")
                          .addChildNode("R1", r1 -> r1
                                  .addPort("A","1")
                                  .addPort("A","2")))
                  .addConnection("CAN-H-TERM", con -> con
                          .addEnd("ECU-CAN","A","1",false)
                          .addEnd("R1","A","1"))
                  .addConnection("CAN-L-TERM", con -> con
                          .addEnd("ECU-CAN","A","2",false)
                          .addEnd("R1","A","2")))
            .addEEComponentSpecification(builder -> builder
                .addHousingComponent("A", hc -> hc
                    .addPinComponents("1","2"))
                    .withComponentNode("ECU-CAN")
            )
            .addEEComponentSpecificationForPartUsage("R1", spec -> spec
                    .withNumericalValueProperty("Resistance", 120.0, session.ohm()))
            .addVirtualPartStructure(bom -> bom
                .addPartUsage("R1", pu -> pu
                        .addEEComponentSpecification("EECS-R1", role -> role
                                .withComponentNode("R1")))
            ));

        session.document("SCHEMATIC","1", builder -> {});

        session.schematic("SCHEMATIC", schematic -> schematic
                .addComponentNodeReusage("DRAW-ECU-CAN","SCHEMATIC", "ECU-CAN", "A100")
        );

        session.harness("HARNESS-1","1", harness -> harness
                .withSchematic("SCHEMATIC")
                .addPartOccurrence("A100*1","ECU-CAN", occ -> occ
                    .defineRole(EEComponentRoleBuilder.class, role -> role
                            .withComponentNode("A100"))));
        // @formatter:on

        assertThatCode(() -> {
            session.writeToStream(TestUtils.createTestFileStream("ecad-wiki-guideline-ee-component-bus-termination"));
            VecValidation.validateXML(session.writeToString(), System.out::println, true);
        }).doesNotThrowAnyException();

    }
}
