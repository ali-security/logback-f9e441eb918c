/*
 * Logback: the reliable, generic, fast and flexible logging framework.
 * Copyright (C) 1999-2025, QOS.ch. All rights reserved.
 *
 * This program and the accompanying materials are dual-licensed under
 * either the terms of the Eclipse Public License v1.0 as published by
 * the Eclipse Foundation
 *
 *   or (per the licensee's choosing)
 *
 * under the terms of the GNU Lesser General Public License version 2.1
 * as published by the Free Software Foundation.
 */

package ch.qos.logback.classic.joran.sanity;

import ch.qos.logback.classic.ClassicTestConstants;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.joran.spi.JoranException;
import ch.qos.logback.core.read.ListAppender;
import ch.qos.logback.core.status.Status;
import ch.qos.logback.core.status.testUtil.StatusChecker;
import ch.qos.logback.core.util.StatusPrinter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.slf4j.spi.MDCAdapter;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Janino-based event evaluators found in a configuration file are disabled
 * (CVE-2024-12798). Configuration must report it and logging must keep working.
 */
public class EvaluatorStubTest {
    static final String DISABLED_REGEX = "Janino-based event evaluation is disabled";

    LoggerContext loggerContext = new LoggerContext();
    JoranConfigurator jc = new JoranConfigurator();
    StatusChecker statusChecker = new StatusChecker(loggerContext);
    MDCAdapter mdcAdapter = new LogbackMDCAdapter();

    @BeforeEach
    void setUp() {
        loggerContext.setMDCAdapter(mdcAdapter);
    }

    @Test
    public void standaloneEventEvaluatorTest() throws JoranException {
        jc.setContext(loggerContext);
        jc.doConfigure(ClassicTestConstants.JORAN_INPUT_PREFIX + "simpleEvaluator.xml");
        statusChecker.assertContainsMatch(Status.ERROR, DISABLED_REGEX);
        //StatusPrinter.print(loggerContext);
    }

    @Test
    public void eventEvaluatorEmbeddedInFilterTest() throws JoranException {
        jc.setContext(loggerContext);
        jc.doConfigure(ClassicTestConstants.JORAN_INPUT_PREFIX + "basicEventEvaluator.xml");
        statusChecker.assertContainsMatch(Status.ERROR, DISABLED_REGEX);

        Logger root = loggerContext.getLogger(Logger.ROOT_LOGGER_NAME);

        ListAppender<ILoggingEvent> listAppender = (ListAppender<ILoggingEvent>) root.getAppender("LIST");
        assertNotNull(listAppender);
        List<ILoggingEvent> eventList = listAppender.list;

        String message = "hello";
        Logger logger = loggerContext.getLogger(this.getClass());
        logger.warn(message);
        assertEquals(1, eventList.size());
        assertEquals(message, eventList.get(0).getMessage());
        StatusPrinter.print(loggerContext);
    }

}
