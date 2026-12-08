/*
 * LibreClinica is distributed under the GNU Lesser General Public License (GNU LGPL).
 * For details see: https://libreclinica.org/license
 */
package org.akaza.openclinica.control.submit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.IntFunction;

import javax.servlet.http.HttpServletResponse;

import org.akaza.openclinica.bean.managestudy.StudyBean;
import org.akaza.openclinica.domain.rule.RuleSetBean;
import org.akaza.openclinica.domain.rule.RuleSetRuleBean;

/** Object-level study checks for rule assignment endpoints; roles are checked by their servlets. */
final class RuleAssignmentAccess {
    private final int studyId;

    /** The requested object does not exist, or does not exist in the current study. */
    abstract static class NotFoundException extends NoSuchElementException {
        private static final long serialVersionUID = 1L;
        private final String messageKey;

        NotFoundException(String message, String messageKey) {
            super(message);
            this.messageKey = messageKey;
        }

        /** Key in the page_messages bundle of the message to show to the user. */
        String getMessageKey() {
            return messageKey;
        }
    }

    static final class RuleSetNotFoundException extends NotFoundException {
        private static final long serialVersionUID = 1L;

        RuleSetNotFoundException() {
            super("Rule set not found", "rule_set_not_found");
        }
    }

    static final class RuleAssignmentNotFoundException extends NotFoundException {
        private static final long serialVersionUID = 1L;

        RuleAssignmentNotFoundException() {
            super("Rule assignment not found", "rule_assignment_not_found");
        }
    }

    static void sendFailure(HttpServletResponse response, RuntimeException failure) throws IOException {
        if (failure instanceof NoSuchElementException) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } else if (failure instanceof IllegalArgumentException) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } else {
            throw failure;
        }
    }

    RuleAssignmentAccess(StudyBean currentStudy) {
        if (currentStudy == null || currentStudy.getId() <= 0) {
            throw new IllegalArgumentException("A current study is required");
        }
        studyId = currentStudy.getId();
    }

    RuleSetBean ruleSet(String id, IntFunction<RuleSetBean> lookup) {
        RuleSetBean ruleSet = lookup.apply(parseId(id));
        if (ruleSet == null) {
            throw new RuleSetNotFoundException();
        }
        if (!belongsToStudy(ruleSet)) {
            throw new RuleSetNotFoundException();
        }
        return ruleSet;
    }

    RuleSetRuleBean rule(String id, IntFunction<RuleSetRuleBean> lookup) {
        RuleSetRuleBean rule = lookup.apply(parseId(id));
        if (rule == null) {
            throw new RuleAssignmentNotFoundException();
        }
        if (!belongsToStudy(rule.getRuleSetBean())) {
            throw new RuleAssignmentNotFoundException();
        }
        return rule;
    }

    List<RuleSetRuleBean> rules(String ids, IntFunction<RuleSetRuleBean> lookup) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Rule assignment IDs are required");
        }
        // Parse every ID before looking anything up; do not produce partial downloads.
        String[] parts = ids.split(",", -1);
        List<Integer> parsed = new ArrayList<>(parts.length);
        for (String part : parts) {
            parsed.add(parseId(part));
        }
        List<RuleSetRuleBean> result = new ArrayList<>(parts.length);
        for (Integer id : parsed) {
            RuleSetRuleBean rule = lookup.apply(id);
            if (rule == null) {
                throw new RuleAssignmentNotFoundException();
            }
            if (!belongsToStudy(rule.getRuleSetBean())) {
                throw new RuleAssignmentNotFoundException();
            }
            result.add(rule);
        }
        return result;
    }

    private boolean belongsToStudy(RuleSetBean ruleSet) {
        return ruleSet != null && ruleSet.getStudyId() != null && ruleSet.getStudyId() == studyId;
    }

    private static int parseId(String id) {
        if (id == null || !id.matches("[0-9]+")) {
            throw new IllegalArgumentException("Invalid rule ID");
        }
        try {
            int parsed = Integer.parseInt(id);
            if (parsed > 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            // Out-of-range numbers are invalid too.
        }
        throw new IllegalArgumentException("Invalid rule ID");
    }
}