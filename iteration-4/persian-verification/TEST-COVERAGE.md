# Iteration 4 - verification coverage

How the automated tests in `src/test/java` map to the SRS, and what still needs a manual or database run.
Run everything with `build-and-test.bat` or `build-and-test.sh`. The last full run on the patched code:
22 tests, 22 passed, 0 failed, stable across three consecutive runs.

## Automated (run by the build script)

| Test class | Tests | SRS items covered |
|---|---|---|
| `ContractSerializationTest` | 8 | AR-RC-04 explicit `serialVersionUID` on every transferred DTO; AR-RC-05 serializable graphs; Persian and Urdu text survives round-trips; AR-RC-06 presentation DTOs carry no answer fields (checked by reflection); ContractInfo defaults |
| `RmiIntegrationTest` | 8 | AR-SV-01/02 registry and binding; AR-RC-12 version handshake refusal; AR-FH-01/02 transport and business failures are distinct and readable; AR-SV-08 no SQL, password or cause crosses the boundary; AR-SV-10 a stopped server can be started again and serves a client; absent binding, wrong registry port, stopped server |
| `ConcurrentClientsTest` | 1 | AR-CC-01 four simultaneous clients; AR-CC-06 each client gets only its own answers |
| `ClientGatewayFailureTest` | 4 | AR-FH-02 version refusal is a business failure, not a transport failure; AR-FH-01 transport failure does not crash the gateway; AR-CL-10 a failed read is not retried silently; AR-CL-09 explicit reconnect recovers |

Hand-written stubs are used throughout (`Stubs.java`, built with `java.lang.reflect.Proxy`). No mocking framework is used (SRS section 11).

## End-to-end check (run against the live server and MySQL)

`run-end-to-end.sh` runs a full administrator-then-learner workflow through the same RMI gateway the Swing client
uses. The final run passed all 10 checks: chapter, structure, content, glossary, question, learner view without
answer key, correct answer scored 100, wrong answer scored 0, and deletion. It does not replace the manual
Swing walkthrough below.

## Not covered by the automated suite (needs a run you do yourself)

| SRS requirement | Why it is not automated here | How to verify |
|---|---|---|
| Functional parity for the 12 use cases through RMI (AR-FP-01 to 03, acceptance 7) | Needs the real BLL and a populated MySQL database | Walk UC-01 to UC-12 on the client with the server running on MySQL |
| Score parity, local against remote (AR-FP-10, acceptance 8, NFR-RL-05) | Needs the real evaluators with stored questions | Enter the same answers on the single-machine build and the distributed build and compare the scores |
| Conflicting writes and optimistic locking (AR-CC-03, AR-CC-04) | The stub facade has no state | Two clients edit the same chapter, and the second save must show the conflict message |
| Two-machine deployment (AR-DP-06, acceptance 2 and 15) | Needs two physical machines | Follow DEPLOYMENT.md sections 6 and 8 |
| Unknown submission outcome after a dropped connection (AR-CL-11, AR-FH-07) | Needs a real network drop during a submission | Disconnect the client's network during a submit, and check the screen shows "outcome unknown" |
| EDT responsiveness while a call is pending (AR-CL-06, AR-CL-07, NFR-PF-04) | Needs the Swing UI running | Start a slow call and check the window still repaints |
| Preservation of unsaved input across a failure (AR-CL-08, AR-FH-03) | Needs the Swing UI running | Type into a form, drop the server, and check the text is still there |
| Existing `persian-client/src/test` tree | Still written against the local BLL and DAO; not compiled by this build | These files must be rewritten against the gateway stubs (or removed by the team). That change touches existing files, so it was not made here |

## Observations from running the tests

- RMI releases a listening port a moment after `stop()` returns. A server started again in the same JVM must wait about one second. This does not affect a classroom deployment, because a server restart there is a new process. The tests wait for the ports to free (`RmiTestSupport.awaitPortsFree`).
- The existing `PersianLearningServer.stop()` unbinds the name, unexports the service gracefully and unexports the registry, which matches AR-SV-10.
