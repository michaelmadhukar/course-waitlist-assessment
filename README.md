# Course Waitlist

A Java service for one course offering, using the assessment's in-memory fallback. The demo fills a one-seat offering, queues a second learner, and promotes that learner after a drop.

## Run locally

Use JDK 21 or later and Maven 3.9 or later. From the repository root:

```sh
mvn clean package
java -cp target/course-waitlist-1.0-SNAPSHOT.jar com.assessment.coursewaitlist.cli.CourseWaitlistApp
```

Run the tests alone with `mvn test`. The assessment checks exercise the public service API.

## Design and assessment notes

- [Design specification](docs/DESIGN.md)
- [AI prompt and use record](docs/AI-USE.md)
