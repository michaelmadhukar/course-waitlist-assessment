package com.assessment.coursewaitlist.cli;

import com.assessment.coursewaitlist.service.CourseWaitlist;

public final class CourseWaitlistApp {
    private CourseWaitlistApp() {}

    public static void main(String[] args) {
        CourseWaitlist offering = new CourseWaitlist(1);
        offering.recordPrerequisite("learner-1", true);
        offering.recordPrerequisite("learner-2", true);

        System.out.println("Learner 1: " + offering.enroll("learner-1"));
        System.out.println("Learner 2: " + offering.enroll("learner-2"));
        System.out.println("Drop learner 1: " + offering.drop("learner-1"));
        System.out.println("Final state: " + offering.snapshot());
    }
}
