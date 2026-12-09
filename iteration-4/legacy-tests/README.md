# Legacy client UI tests (Iteration 3)

These tests were moved out of `persian-client/src/test` because they were written against the single-machine
business layer (`BusinessFacade`, `StubDAOFactory`, `QuestionDTO`) and no longer compile against the RMI client.
They are kept here for reference. They are not run by the build.

To restore Swing coverage, rewrite them against the RMI client gateway using hand-written remote stubs
(see `persian-verification/src/test/java/.../ClientGatewayFailureTest.java` for the pattern), then move them
back into `persian-client/src/test`.
