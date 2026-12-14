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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VEC 1.2 split the pin component type "Power" into "PowerSupply" and "PowerDistribution" and renamed
 * "Not connected" to "NotConnected" (KBLFRM-799). A pin component type is converted to the literal of the version it
 * is read in, except the power literals of VEC 1.2: VEC 1.1 keeps them as values of its open enumeration, as "Power"
 * could not tell a distributing pin with the signal direction "In" from a supplying one.
 */
class Vec11To12PinComponentTypeTest {

    private final CompatibilityContext context = new Vec11XTo12XCompatibilityWrapper().getContext();

    @ParameterizedTest
    @CsvSource({
            "Switch, Switch",
            "Coil, Coil",
            "Ground, Ground",
            "PowerSupply, PowerSupply",
            "PowerDistribution, PowerDistribution",
            "Signal, Signal",
            "NotConnected, Not connected",
            "notconnected, Not connected",
            "Custom, Custom"
    })
    void downgradeReadsThePinComponentTypeWithTheLiteralOfVec11(final String vec12Type, final String vec11Type) {
        final com.foursoft.harness.vec.v113.VecPinComponent downgraded = downgrade(vec12Type);

        assertThat(downgraded.getPinComponentType()).isEqualTo(vec11Type);
    }

    @ParameterizedTest
    @EnumSource(value = com.foursoft.harness.vec.v12x.VecPinComponentType.class,
            mode = EnumSource.Mode.EXCLUDE, names = {"POWER_SUPPLY", "POWER_DISTRIBUTION"})
    void downgradeWritesEveryLiteralOfVec12ButThePowerLiteralsAsALiteralOfVec11(
            final com.foursoft.harness.vec.v12x.VecPinComponentType vec12Type) {
        final com.foursoft.harness.vec.v113.VecPinComponent downgraded = downgrade(vec12Type.value());

        // The generated enumeration holds exactly the literals the strict schema of VEC 1.1.3 accepts.
        assertThat(com.foursoft.harness.vec.v113.VecPinComponentType.fromValue(downgraded.getPinComponentType()))
                .isNotNull();
    }

    @Test
    void downgradeKeepsAMissingPinComponentType() {
        assertThat(downgrade(null).getPinComponentType()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "Not connected, NotConnected",
            "PowerDistribution, PowerDistribution"
    })
    void settingAPinComponentTypeOnADowngradedPinWritesTheLiteralOfVec12(final String vec11Type,
                                                                         final String vec12Type) {
        final com.foursoft.harness.vec.v12x.VecPinComponent source =
                new com.foursoft.harness.vec.v12x.VecPinComponent();
        final com.foursoft.harness.vec.v113.VecPinComponent downgraded = proxy(source);

        downgraded.setPinComponentType(vec11Type);

        assertThat(source.getPinComponentType()).isEqualTo(vec12Type);
    }

    @ParameterizedTest
    @CsvSource({
            "Switch, Switch",
            "Coil, Coil",
            "Ground, Ground",
            "Power, PowerSupply",
            "Signal, Signal",
            "Not connected, NotConnected",
            "NOT CONNECTED, NotConnected",
            "PowerDistribution, PowerDistribution",
            "Custom, Custom"
    })
    void upgradeReadsThePinComponentTypeWithTheLiteralOfVec12(final String vec11Type, final String vec12Type) {
        final com.foursoft.harness.vec.v12x.VecPinComponent upgraded = upgrade(vec11Type);

        assertThat(upgraded.getPinComponentType()).isEqualTo(vec12Type);
    }

    @ParameterizedTest
    @CsvSource({
            "In, PowerSupply",
            "In In, PowerSupply",
            "Out, PowerDistribution",
            "InOut, PowerDistribution",
            "In Out, PowerDistribution"
    })
    void upgradeReadsPowerBySignalDirectionsOfThePin(final String directions, final String vec12Type) {
        // A PowerSupply pin always has the direction In; any other direction makes the pin distribute power.
        final com.foursoft.harness.vec.v113.VecPinComponent source =
                new com.foursoft.harness.vec.v113.VecPinComponent();
        source.setPinComponentType("Power");
        for (final String direction : directions.split(" ")) {
            final com.foursoft.harness.vec.v113.VecPinComponentBehavior behaviour =
                    new com.foursoft.harness.vec.v113.VecPinComponentBehavior();
            behaviour.setSignalDirection(com.foursoft.harness.vec.v113.VecSignalDirection.fromValue(direction));
            source.getBehaviours().add(behaviour);
        }

        final com.foursoft.harness.vec.v12x.VecPinComponent upgraded = proxy(source);

        assertThat(upgraded.getPinComponentType()).isEqualTo(vec12Type);
    }

    @Test
    void upgradeKeepsADistributingPinWithTheSignalDirectionIn() {
        // A relay takes the power it distributes in through such a pin; "Power" would come back as PowerSupply.
        final com.foursoft.harness.vec.v113.VecPinComponentBehavior behaviour =
                new com.foursoft.harness.vec.v113.VecPinComponentBehavior();
        behaviour.setSignalDirection(com.foursoft.harness.vec.v113.VecSignalDirection.IN);
        final com.foursoft.harness.vec.v113.VecPinComponent source =
                new com.foursoft.harness.vec.v113.VecPinComponent();
        source.setPinComponentType("PowerDistribution");
        source.getBehaviours().add(behaviour);

        final com.foursoft.harness.vec.v12x.VecPinComponent upgraded = proxy(source);

        assertThat(upgraded.getPinComponentType()).isEqualTo("PowerDistribution");
    }

    @Test
    void settingPowerOnADowngradedPinWritesTheLiteralOfItsSignalDirection() {
        final com.foursoft.harness.vec.v12x.VecPinComponentBehavior behaviour =
                new com.foursoft.harness.vec.v12x.VecPinComponentBehavior();
        behaviour.setSignalDirection(com.foursoft.harness.vec.v12x.VecSignalDirection.OUT);
        final com.foursoft.harness.vec.v12x.VecPinComponent source =
                new com.foursoft.harness.vec.v12x.VecPinComponent();
        source.getBehaviours().add(behaviour);
        final com.foursoft.harness.vec.v113.VecPinComponent downgraded = proxy(source);

        downgraded.setPinComponentType("Power");

        assertThat(source.getPinComponentType()).isEqualTo("PowerDistribution");
    }

    @ParameterizedTest
    @EnumSource(com.foursoft.harness.vec.v113.VecPinComponentType.class)
    void upgradeWritesEveryLiteralOfVec11AsALiteralOfVec12(
            final com.foursoft.harness.vec.v113.VecPinComponentType vec11Type) {
        final com.foursoft.harness.vec.v12x.VecPinComponent upgraded = upgrade(vec11Type.value());

        assertThat(com.foursoft.harness.vec.v12x.VecPinComponentType.fromValue(upgraded.getPinComponentType()))
                .isNotNull();
    }

    @ParameterizedTest
    @CsvSource({
            "NotConnected, Not connected",
            "PowerDistribution, PowerDistribution"
    })
    void settingAPinComponentTypeOnAnUpgradedPinWritesTheLiteralOfVec11(final String vec12Type,
                                                                        final String vec11Type) {
        final com.foursoft.harness.vec.v113.VecPinComponent source =
                new com.foursoft.harness.vec.v113.VecPinComponent();
        final com.foursoft.harness.vec.v12x.VecPinComponent upgraded = proxy(source);

        upgraded.setPinComponentType(vec12Type);

        assertThat(source.getPinComponentType()).isEqualTo(vec11Type);
    }

    private com.foursoft.harness.vec.v113.VecPinComponent downgrade(final String type) {
        final com.foursoft.harness.vec.v12x.VecPinComponent source =
                new com.foursoft.harness.vec.v12x.VecPinComponent();
        source.setPinComponentType(type);
        return proxy(source);
    }

    private com.foursoft.harness.vec.v12x.VecPinComponent upgrade(final String type) {
        final com.foursoft.harness.vec.v113.VecPinComponent source =
                new com.foursoft.harness.vec.v113.VecPinComponent();
        source.setPinComponentType(type);
        return proxy(source);
    }

    private <T> T proxy(final Object source) {
        return context.getWrapperProxyFactory().createProxy(source);
    }

}
