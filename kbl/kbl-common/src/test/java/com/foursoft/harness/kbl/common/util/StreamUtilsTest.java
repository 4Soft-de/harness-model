/*-
 * ========================LICENSE_START=================================
 * KBL Common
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
package com.foursoft.harness.kbl.common.util;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class StreamUtilsTest {

    @Test
    void findOneOrNoneReturnsEmptyForEmptyStream() {
        final Optional<String> result = collectOnDebug(Stream.empty());

        assertThat(result).isEmpty();
    }

    @Test
    void findOneOrNoneReturnsTheOnlyElement() {
        final Optional<String> result = collectOnDebug(Stream.of("a"));

        assertThat(result).contains("a");
    }

    @Test
    void findOneOrNoneLogsWithStacktraceOnDebugIfMoreThanOneElement() {
        final List<ILoggingEvent> events = new ArrayList<>();

        final Optional<String> result = collectWithLogLevel(Level.DEBUG, Stream.of("a", "b"), events);

        assertThat(result).contains("a");
        assertThat(events)
                .singleElement()
                .satisfies(event -> assertThat(event.getLevel()).isEqualTo(Level.DEBUG))
                .satisfies(event -> assertThat(event.getFormattedMessage()).endsWith("All elements: [a, b]"))
                // the exception only carries the calling stacktrace
                .satisfies(event -> assertThat(event.getThrowableProxy()).isNotNull());
    }

    @Test
    void findOneOrNoneLogsNothingWithoutDebugIfMoreThanOneElement() {
        final List<ILoggingEvent> events = new ArrayList<>();

        final Optional<String> result = collectWithLogLevel(Level.INFO, Stream.of("a", "b"), events);

        assertThat(result).contains("a");
        assertThat(events).isEmpty();
    }

    private Optional<String> collectOnDebug(final Stream<String> stream) {
        return collectWithLogLevel(Level.DEBUG, stream, new ArrayList<>());
    }

    private Optional<String> collectWithLogLevel(final Level level, final Stream<String> stream,
                                                 final List<ILoggingEvent> events) {
        final Logger logger = ((LoggerContext) LoggerFactory.getILoggerFactory()).getLogger(StreamUtils.class);
        final Level originalLevel = logger.getLevel();
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.setLevel(level);
        logger.addAppender(appender);
        try {
            return stream.collect(StreamUtils.findOneOrNone());
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(originalLevel);
            appender.stop();
            events.addAll(appender.list);
        }
    }

}
