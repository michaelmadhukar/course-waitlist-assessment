# Design specification

## Boundary and API

Each `CourseWaitlist` owns one offering with a fixed, positive seat capacity. An offering starts empty. The service lives in `com.assessment.coursewaitlist.service`. The demo in `com.assessment.coursewaitlist.cli` calls the public service API and owns the console output. Both packages are built in one Maven module.

| Method | Contract |
| --- | --- |
| `recordPrerequisite(id, completed)` | Records whether the learner has completed the offering's single prerequisite. An absent record means incomplete. Invalid IDs raise an argument error. |
| `enroll(id)` | Returns a typed result for enrollment, waitlisting, an existing enrollment or waitlist entry, a missing prerequisite, or an invalid ID. |
| `drop(id)` | Drops an enrolled learner and returns the ID of the promoted learner when there is one. Invalid IDs and learners without an active enrollment return distinct statuses with no promotion. |
| `snapshot()` | Returns capacity, an immutable set of enrolled IDs, and an immutable list in waitlist order. |

IDs are opaque and case-sensitive. Null, empty, and whitespace-only IDs are invalid. All other IDs are compared exactly as supplied. A learner can have one active place and may apply again after dropping.

## State and promotion

A hash set stores enrolled IDs. An insertion-ordered set stores waitlisted IDs, so a retry cannot duplicate an entry or reset its position. The two sets stay disjoint, enrollment never exceeds capacity, and a nonempty waitlist implies the offering is full after each operation.

Enrollment checks existing enrollment first, then current prerequisite status. An eligible learner takes an open seat or joins the tail of the waitlist. If a learner loses eligibility after joining, their entry stays in place until a promotion scan reaches it. This allows eligibility to be restored before their turn. When a seat opens, the service removes candidates from the head, discards those who no longer qualify, and promotes the first eligible learner. It leaves the seat open if the scan exhausts the waitlist. A discarded learner who qualifies again can make a fresh request at the tail. Changes in prerequisite status apply to new enrollment and promotion decisions. Existing enrollments stay active until dropped.

## Concurrency and limitations

One instance lock serializes enrollment, drop and promotion, prerequisite updates, and snapshot creation. Concurrent requests are ordered by lock acquisition. The same lock covers releasing and refilling a seat, so another request cannot take it ahead of an eligible waiter. The work under the lock uses only local collections. A drop costs time proportional to the number of queue entries inspected.

State is lost at process exit and is isolated to one instance. The service takes prerequisite completion as an input from its caller. A waitlisted learner cannot cancel through this API, and a delayed drop retry received after the same learner reenrolls acts on the new enrollment. A caller that needs cross-enrollment retry guarantees would need an enrollment identifier or an idempotency key.
