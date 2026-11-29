/*
 * LibreClinica is distributed under the
 * GNU Lesser General Public License (GNU LGPL).

 * For details see: https://libreclinica.org/license
 * copyright (C) 2020 - 2026 LibreClinica
 */
package org.akaza.openclinica.service.crfdata;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.akaza.openclinica.bean.core.SubjectEventStatus;
import org.akaza.openclinica.bean.managestudy.StudyEventBean;
import org.akaza.openclinica.bean.submit.EventCRFBean;
import org.akaza.openclinica.bean.submit.ItemDataBean;
import org.junit.Test;

/**
 * Decision behind isInClosedStudyEvent (#481): a stored item whose event cannot be read counts as closed,
 * because the DAOs return an empty bean (id 0) and an empty StudyEventBean says SCHEDULED.
 */
public class ClosedStudyEventTest {
    private static final ItemDataBean STORED = item(7);

    @Test
    public void openAndClosedStatuses() {
        assertFalse(closed(STORED, STORED, eventCrf(1), event(2, SubjectEventStatus.SCHEDULED)));
        assertFalse(closed(STORED, STORED, eventCrf(1), event(2, SubjectEventStatus.DATA_ENTRY_STARTED)));
        assertTrue(closed(STORED, STORED, eventCrf(1), event(2, SubjectEventStatus.LOCKED)));
        assertTrue(closed(STORED, STORED, eventCrf(1), event(2, SubjectEventStatus.SIGNED)));
        assertTrue(closed(STORED, STORED, eventCrf(1), event(2, SubjectEventStatus.STOPPED)));
    }

    @Test
    public void unreadableEventIsClosed() {
        assertTrue("item re-read failed", closed(STORED, new ItemDataBean(), new EventCRFBean(), new StudyEventBean()));
        assertTrue("event CRF not found", closed(STORED, STORED, new EventCRFBean(), event(2, SubjectEventStatus.SCHEDULED)));
        assertTrue("study event not found", closed(STORED, STORED, eventCrf(1), new StudyEventBean()));
        assertTrue("no status", closed(STORED, STORED, eventCrf(1), event(2, null)));
        assertTrue("unknown status id", closed(STORED, STORED, eventCrf(1), event(2, SubjectEventStatus.get(0))));
    }

    @Test
    public void itemNotStoredIsInNoEvent() {
        assertFalse(closed(new ItemDataBean(), new ItemDataBean(), new EventCRFBean(), new StudyEventBean()));
    }

    private static boolean closed(ItemDataBean item, ItemDataBean stored, EventCRFBean eventCrf, StudyEventBean event) {
        return DynamicsMetadataService.isClosedStudyEvent(item, stored, eventCrf, event);
    }

    private static ItemDataBean item(int id) {
        ItemDataBean bean = new ItemDataBean();
        bean.setId(id);
        return bean;
    }

    private static EventCRFBean eventCrf(int id) {
        EventCRFBean bean = new EventCRFBean();
        bean.setId(id);
        return bean;
    }

    private static StudyEventBean event(int id, SubjectEventStatus status) {
        StudyEventBean bean = new StudyEventBean();
        bean.setId(id);
        bean.setSubjectEventStatus(status);
        return bean;
    }
}
