package com.assessment.coursewaitlist.service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import static com.assessment.coursewaitlist.service.CourseWaitlist.DropStatus.DROPPED;
import static com.assessment.coursewaitlist.service.CourseWaitlist.DropStatus.NOT_ENROLLED;
import static com.assessment.coursewaitlist.service.CourseWaitlist.EnrollmentResult.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public final class CourseWaitlistTest {
    private final CourseWaitlist offering = new CourseWaitlist(1);

    @Test
    void testEligibleLearnerTakesAvailableSeatOnce() {
        qualify("a");
        assertEquals(ENROLLED, offering.enroll("a"));
        assertEquals(ALREADY_ENROLLED, offering.enroll("a"));
        assertState(Set.of("a"), List.of());
    }

    @Test
    void testFullOfferingQueuesOnceAndPromotesInFifoOrder() {
        qualify("a", "b", "c");
        assertEquals(ENROLLED, offering.enroll("a"));
        assertEquals(WAITLISTED, offering.enroll("b"));
        assertEquals(WAITLISTED, offering.enroll("c"));
        assertEquals(ALREADY_WAITLISTED, offering.enroll("b"));
        assertState(Set.of("a"), List.of("b", "c"));

        assertEquals(new CourseWaitlist.DropResult(DROPPED, Optional.of("b")), offering.drop("a"));
        assertState(Set.of("b"), List.of("c"));
        assertEquals(new CourseWaitlist.DropResult(DROPPED, Optional.of("c")), offering.drop("b"));
        assertState(Set.of("c"), List.of());
    }

    @Test
    void testPrerequisiteIsRequiredWithAndWithoutAvailableSeats() {
        assertEquals(PREREQUISITE_MISSING, offering.enroll("b"));
        assertState(Set.of(), List.of());
        qualify("a");
        offering.enroll("a");
        assertEquals(PREREQUISITE_MISSING, offering.enroll("b"));
        assertState(Set.of("a"), List.of());
    }

    @Test
    void testPromotionDiscardsIneligibleHeadAndPreservesRemainingOrder() {
        qualify("a", "b", "c", "d");
        offering.enroll("a");
        offering.enroll("b");
        offering.enroll("c");
        offering.enroll("d");
        offering.recordPrerequisite("b", false);

        assertEquals(PREREQUISITE_MISSING, offering.enroll("b"));
        assertState(Set.of("a"), List.of("b", "c", "d"));
        assertEquals(new CourseWaitlist.DropResult(DROPPED, Optional.of("c")), offering.drop("a"));
        assertState(Set.of("c"), List.of("d"));

        qualify("b");
        assertEquals(WAITLISTED, offering.enroll("b"));
        assertState(Set.of("c"), List.of("d", "b"));
    }

    @Test
    void testDropLeavesSeatFreeWhenNoWaiterRemainsEligible() {
        qualify("a", "b", "c");
        offering.enroll("a");
        offering.enroll("b");
        offering.recordPrerequisite("b", false);
        assertEquals(new CourseWaitlist.DropResult(DROPPED, Optional.empty()), offering.drop("a"));
        assertState(Set.of(), List.of());
        assertEquals(ENROLLED, offering.enroll("c"));
    }

    @Test
    void testInvalidAndRepeatedDropsPreserveState() {
        qualify("a", "b", "c");
        offering.enroll("a");
        offering.enroll("b");
        offering.enroll("c");
        assertEquals(INVALID_LEARNER_ID, offering.enroll(null));
        assertEquals(INVALID_LEARNER_ID, offering.enroll(" "));
        assertEquals(CourseWaitlist.DropStatus.INVALID_LEARNER_ID, offering.drop(null).status());
        assertEquals(CourseWaitlist.DropStatus.INVALID_LEARNER_ID, offering.drop("\t").status());
        assertEquals(NOT_ENROLLED, offering.drop("unknown").status());
        assertEquals(NOT_ENROLLED, offering.drop("b").status());
        assertState(Set.of("a"), List.of("b", "c"));

        offering.drop("a");
        assertEquals(new CourseWaitlist.DropResult(NOT_ENROLLED, Optional.empty()), offering.drop("a"));
        assertState(Set.of("b"), List.of("c"));
    }

    @Test
    void testConcurrentRequestsForLastSeatEnqueueExactlyOneLearner() throws Exception {
        qualify("a", "b");
        var executor = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try {
            var first = executor.submit(() -> enrollAfterStart("a", ready, start));
            var second = executor.submit(() -> enrollAfterStart("b", ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS), "Both requests should reach the start gate");
            start.countDown();

            var results = List.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS));
            assertTrue(results.containsAll(List.of(ENROLLED, WAITLISTED)));
            String winner = results.getFirst() == ENROLLED ? "a" : "b";
            String waiter = winner.equals("a") ? "b" : "a";
            assertState(Set.of(winner), List.of(waiter));
        } finally {
            executor.shutdownNow();
        }
    }

    private CourseWaitlist.EnrollmentResult enrollAfterStart(
            String learnerId, CountDownLatch ready, CountDownLatch start) throws InterruptedException {
        ready.countDown();
        start.await();
        return offering.enroll(learnerId);
    }

    private void qualify(String... learners) {
        for (String learner : learners) {
            offering.recordPrerequisite(learner, true);
        }
    }

    private void assertState(Set<String> enrolled, List<String> waiting) {
        assertEquals(new CourseWaitlist.Snapshot(1, enrolled, waiting), offering.snapshot());
    }
}
