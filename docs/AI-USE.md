# AI prompt and use record

## Prompt used

The original request included recruiter correspondence and the assessment attachment. This is the engineering task from that prompt, condensed and stripped of contact information.

> Complete the attached AI Engineering Assessment. The starter project and rubric are unavailable, so use the in-memory fallback. Implement enrollment, drop, and FIFO waitlist promotion for one offering. Document the prerequisite and waitlist policy and deliver runnable code, focused tests, a design specification, setup instructions, limitations, and a record of AI use and verification.

Codex inspected the Maven skeleton, proposed the data structures and eligibility policy, implemented the service and demo, wrote tests, and drafted the documentation. The engineering decisions and verification are recorded below.

| AI response or suggestion | Disposition | Where it was applied and how it was checked |
| --- | --- | --- |
| Use a set for enrollment and an insertion-ordered set for the queue. | Accepted. | `CourseWaitlist.java`. Tests check both duplicate outcomes, queue order, and two successive promotions. |
| Recheck prerequisites on promotion and remove candidates who have become ineligible. | Accepted. | `CourseWaitlist.java` and `DESIGN.md`. Tests revoke eligibility while a learner is queued, confirm the next eligible learner gets the seat, and verify that a discarded learner rejoins at the tail. Another test covers the seat staying open after the queue is exhausted. |
| Serialize operations on an offering so seat release and promotion are atomic. | Accepted. | `CourseWaitlist.java`. A two-thread test checks that simultaneous requests for the final seat result in exactly one enrollment and one waitlist entry. The critical section was also reviewed against the capacity and ordering invariants. |
| Reuse the skeleton's JUnit 3 dependency. | Rejected after checking the local Maven setup. | The offline Maven repository lacked the JUnit 3 Surefire provider. The tests use JUnit Jupiter instead. The clean build verified that test discovery, execution, and packaging worked together. |

## Verification

The test cases derive expected outcomes from the assessment criteria and assert final state as well as returned results. The source was checked against the design invariants by tracing enrollment, promotion, and rejected requests. Codex ran the checks in this record. A separate candidate review has not been recorded.

The clean build ran on Microsoft OpenJDK 21.0.10, targeting Java 21, with Maven 3.10.1. All 7 tests passed, and the packaged demo promoted the queued learner. The local sandbox needed an in-process cache lock for the existing read-only Maven cache.

```sh
mvn -o -B "-Daether.syncContext.named.factory=rwlock-local" clean package
java -cp target/course-waitlist-1.0-SNAPSHOT.jar com.assessment.coursewaitlist.cli.CourseWaitlistApp
```
