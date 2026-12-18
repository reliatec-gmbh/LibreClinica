/*
 * LibreClinica is distributed under the
 * GNU Lesser General Public License (GNU LGPL).

 * For details see: https://libreclinica.org/license
 * copyright (C) 2003 - 2011 Akaza Research
 * copyright (C) 2003 - 2019 OpenClinica
 * copyright (C) 2020 - 2026 LibreClinica
 */
package org.akaza.openclinica.logic.expressionTree;

import org.akaza.openclinica.bean.core.ItemDataType;
import org.akaza.openclinica.bean.submit.ItemBean;
import org.akaza.openclinica.domain.rule.RuleSetBean;
import org.akaza.openclinica.domain.rule.expression.Context;
import org.akaza.openclinica.domain.rule.expression.ExpressionBean;
import org.akaza.openclinica.domain.rule.expression.ExpressionObjectWrapper;
import org.akaza.openclinica.exception.OpenClinicaSystemException;
import org.akaza.openclinica.service.rule.expression.ExpressionService;
import org.apache.commons.dbcp.BasicDataSource;

import junit.framework.TestCase;

/**
 * The test evaluation done when rules are uploaded: a partial date (PDATE) cannot be ordered (#505).
 */
public class PartialDateRuleTest extends TestCase {

    private static final Operator[] RELATIONAL =
        { Operator.GREATER_THAN, Operator.GREATER_THAN_EQUAL, Operator.LESS_THAN, Operator.LESS_THAN_EQUAL };

    /** A variable whose item has the given type; only the calls that need the database are replaced. */
    private static OpenClinicaVariableNode item(String oid, final ItemDataType type) {
        RuleSetBean ruleSet = new RuleSetBean();
        ruleSet.setTarget(new ExpressionBean(Context.OC_RULES_V1, "SE_V.F_AE.IG_AE.I_TARGET"));
        ExpressionObjectWrapper wrapper = new ExpressionObjectWrapper(new BasicDataSource(), null, null, ruleSet);
        OpenClinicaVariableNode node = new OpenClinicaVariableNode(oid, wrapper, new OpenClinicaExpressionParser());
        node.expressionService = new ExpressionService(wrapper) {
            @Override
            public boolean ruleExpressionChecker(String expression) {
                return true;
            }

            @Override
            public String getSSZoneId() {
                return null;
            }

            @Override
            public ItemBean getItemBeanFromExpression(String expression) {
                ItemBean item = new ItemBean();
                item.setItemDataTypeId(type.getId());
                return item;
            }
        };
        return node;
    }

    private static void assertRejected(Operator op, ExpressionNode left, ExpressionNode right) {
        try {
            new RelationalOpNode(op, left, right).testValue();
        } catch (OpenClinicaSystemException e) {
            assertEquals("OCRERR_0053", e.getErrorCode());
            assertEquals("I_PDATE", e.getErrorParams()[0]);
            return;
        }
        fail(op + " was accepted");
    }

    public void testPartialDateIsRejectedInRelationalExpressions() {
        for (Operator op : RELATIONAL) {
            assertRejected(op, item("I_PDATE", ItemDataType.PDATE), item("_CURRENT_DATE", ItemDataType.DATE));
            assertRejected(op, item("_CURRENT_DATE", ItemDataType.DATE), item("I_PDATE", ItemDataType.PDATE));
            assertRejected(op, item("I_PDATE", ItemDataType.PDATE), item("I_DATE", ItemDataType.DATE));
            assertRejected(op, item("I_PDATE", ItemDataType.PDATE), new ConstantNode("2026-01-01"));
            assertRejected(op, item("I_PDATE", ItemDataType.PDATE), item("I_PDATE", ItemDataType.PDATE));
        }
    }

    /** The test value of a DATE is 2008-01-01. */
    public void testDateIsStillCompared() {
        for (Operator op : RELATIONAL) {
            String expected = String.valueOf(op == Operator.LESS_THAN || op == Operator.LESS_THAN_EQUAL);
            assertEquals(expected, new RelationalOpNode(op, item("I_DATE", ItemDataType.DATE), item("_CURRENT_DATE", ItemDataType.DATE)).testValue());
        }
    }

    public void testPartialDateIsStillAcceptedWithEquality() {
        assertEquals("true", new EqualityOpNode(Operator.EQUAL, item("I_PDATE", ItemDataType.PDATE), new ConstantNode("")).testValue());
        assertEquals("false", new EqualityOpNode(Operator.NOT_EQUAL, item("I_PDATE", ItemDataType.PDATE), new ConstantNode("")).testValue());
    }
}
