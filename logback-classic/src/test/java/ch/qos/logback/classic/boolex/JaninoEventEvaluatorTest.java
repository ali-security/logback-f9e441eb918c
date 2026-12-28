/**
 * Logback: the reliable, generic, fast and flexible logging framework.
 * Copyright (C) 1999-2024, QOS.ch. All rights reserved.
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
package ch.qos.logback.classic.boolex;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.core.boolex.EvaluationException;
import ch.qos.logback.core.boolex.Matcher;
import ch.qos.logback.core.filter.EvaluatorFilter;
import ch.qos.logback.core.spi.FilterReply;
import ch.qos.logback.core.status.Status;
import ch.qos.logback.core.status.testUtil.StatusChecker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Janino-based evaluation allows arbitrary code found in a configuration file to
 * be executed (CVE-2024-12798). The evaluator must never start nor execute its
 * expression.
 */
public class JaninoEventEvaluatorTest {

    static final String SIDE_EFFECT_KEY = "JaninoEventEvaluatorTest.sideEffect";
    static final String DISABLED_REGEX = "Janino-based event evaluation is disabled";

    LoggerContext loggerContext = new LoggerContext();
    Logger logger = loggerContext.getLogger(JaninoEventEvaluatorTest.class);
    StatusChecker statusChecker = new StatusChecker(loggerContext);
    JaninoEventEvaluator jee = new JaninoEventEvaluator();

    @BeforeEach
    public void setUp() {
        System.clearProperty(SIDE_EFFECT_KEY);
        jee.setContext(loggerContext);
        jee.setName("jee");
    }

    @AfterEach
    public void tearDown() {
        System.clearProperty(SIDE_EFFECT_KEY);
    }

    ILoggingEvent makeLoggingEvent() {
        return new LoggingEvent(this.getClass().getName(), logger, Level.INFO, "Some message", null, null);
    }

    @Test
    public void evaluatorDoesNotStart() throws EvaluationException {
        jee.setExpression("message.equals(\"Some message\")");
        jee.start();

        assertFalse(jee.isStarted());
        statusChecker.assertContainsMatch(Status.ERROR, DISABLED_REGEX);
        assertFalse(jee.evaluate(makeLoggingEvent()));
    }

    @Test
    public void evaluatorWithMatcherDoesNotStart() throws EvaluationException {
        Matcher matcherX = new Matcher();
        matcherX.setName("x");
        matcherX.setRegex("^Some\\s.*");
        matcherX.start();

        jee.setExpression("x.matches(message)");
        jee.addMatcher(matcherX);
        jee.start();

        assertFalse(jee.isStarted());
        assertFalse(jee.evaluate(makeLoggingEvent()));
    }

    @Test
    public void expressionIsNeverExecuted() throws EvaluationException {
        jee.setExpression("System.setProperty(\"" + SIDE_EFFECT_KEY + "\", message) == null");
        jee.start();

        assertFalse(jee.isStarted());
        assertFalse(jee.evaluate(makeLoggingEvent()));
        assertNull(System.getProperty(SIDE_EFFECT_KEY));
    }

    @Test
    public void blockIsNeverExecuted() throws EvaluationException {
        jee.setExpression("System.setProperty(\"" + SIDE_EFFECT_KEY + "\", message); return true;");
        jee.start();

        assertFalse(jee.isStarted());
        assertFalse(jee.evaluate(makeLoggingEvent()));
        assertNull(System.getProperty(SIDE_EFFECT_KEY));
    }

    @Test
    public void evaluatorFilterRemainsNeutral() {
        EvaluatorFilter<ILoggingEvent> ef = new EvaluatorFilter<ILoggingEvent>();
        ef.setContext(loggerContext);
        ef.setOnMatch(FilterReply.DENY);
        ef.setOnMismatch(FilterReply.DENY);

        jee.setExpression("System.setProperty(\"" + SIDE_EFFECT_KEY + "\", message) == null");
        jee.start();

        ef.setEvaluator(jee);
        ef.start();

        assertEquals(FilterReply.NEUTRAL, ef.decide(makeLoggingEvent()));
        assertNull(System.getProperty(SIDE_EFFECT_KEY));
    }
}
