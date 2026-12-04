package com.assessment.coursewaitlist.service;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class CourseWaitlist {
    public enum EnrollmentResult {
        ENROLLED, WAITLISTED, ALREADY_ENROLLED, ALREADY_WAITLISTED,
        PREREQUISITE_MISSING, INVALID_LEARNER_ID
    }

    public enum DropStatus {
        DROPPED, NOT_ENROLLED, INVALID_LEARNER_ID
    }

    public record DropResult(DropStatus status, Optional<String> promotedLearner) {}

    public record Snapshot(int capacity, Set<String> enrolled, List<String> waitlist) {}

    private final int capacity;
    private final Set<String> prerequisitesMet = new HashSet<>();
    private final Set<String> enrolled = new HashSet<>();
    private final Set<String> waitlist = new LinkedHashSet<>();

    public CourseWaitlist(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }

    public synchronized void recordPrerequisite(String learnerId, boolean completed) {
        if (invalidId(learnerId)) {
            throw new IllegalArgumentException("Learner ID must contain a non-whitespace character");
        }
        if (completed) {
            prerequisitesMet.add(learnerId);
        } else {
            prerequisitesMet.remove(learnerId);
        }
    }

    public synchronized EnrollmentResult enroll(String learnerId) {
        if (invalidId(learnerId)) {
            return EnrollmentResult.INVALID_LEARNER_ID;
        }
        if (enrolled.contains(learnerId)) {
            return EnrollmentResult.ALREADY_ENROLLED;
        }
        if (!prerequisitesMet.contains(learnerId)) {
            return EnrollmentResult.PREREQUISITE_MISSING;
        }
        if (waitlist.contains(learnerId)) {
            return EnrollmentResult.ALREADY_WAITLISTED;
        }
        if (enrolled.size() < capacity) {
            enrolled.add(learnerId);
            return EnrollmentResult.ENROLLED;
        }
        waitlist.add(learnerId);
        return EnrollmentResult.WAITLISTED;
    }

    public synchronized DropResult drop(String learnerId) {
        if (invalidId(learnerId)) {
            return new DropResult(DropStatus.INVALID_LEARNER_ID, Optional.empty());
        }
        if (!enrolled.remove(learnerId)) {
            return new DropResult(DropStatus.NOT_ENROLLED, Optional.empty());
        }

        Iterator<String> candidates = waitlist.iterator();
        while (candidates.hasNext()) {
            String candidate = candidates.next();
            candidates.remove();
            if (prerequisitesMet.contains(candidate)) {
                enrolled.add(candidate);
                return new DropResult(DropStatus.DROPPED, Optional.of(candidate));
            }
        }
        return new DropResult(DropStatus.DROPPED, Optional.empty());
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(capacity, Set.copyOf(enrolled), List.copyOf(waitlist));
    }

    private static boolean invalidId(String learnerId) {
        return learnerId == null || learnerId.isBlank();
    }
}
