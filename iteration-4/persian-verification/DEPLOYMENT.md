# Persian Language Learning App - Iteration 4 Deployment Guide

The application is split into three artifacts built from the Iteration 4 folder:

| Artifact | Runs on | Contains |
|---|---|---|
| `persian-contract.jar` | both machines | Remote interfaces and DTOs (the shared contract) |
| `persian-server.jar` | server machine | RMI facade, business logic, evaluators, DAL, MySQL access |
| `persian-client.jar` | each classroom machine | Swing UI and the RMI client gateway (no database, no scoring) |

The client and server must be built from the same contract. The handshake refuses a mismatched
`ContractInfo.VERSION` with a clear message.

## 0. Before you build: apply the compile fixes (required)

The current `persian-client` sources do not compile. `ResponseEditorFactory.java` still casts to the
answer-bearing question DTOs, and two server test files import `ComponentType` and `ExerciseType` from the
old package. The fixes are in `iteration4-compile-fixes.patch` (three existing files, 30 changed lines).
Apply it from the Iteration 4 folder:

    patch -p1 < persian-verification/iteration4-compile-fixes.patch

The build script stops with a message naming this step if the patch has not been applied.

## 1. Prerequisites

- JDK 17 or newer (tested with OpenJDK 21), with `javac` and `jar` on the PATH.
- MySQL or MariaDB on the server machine only, with the schema from `persian-server/database/schema.sql`.
- Both machines on the same classroom network.

### Tested install (Ubuntu 24.04, used for the final verification run)

    sudo apt-get install -y openjdk-21-jdk mariadb-server
    sudo mysql < ../persian-server/database/schema.sql      # creates database persian_app and its tables
    # edit ../persian-server/db.properties: DB_HOST=localhost, DB_PORT=3306, DB_NAME=persian_app,
    # DB_USER and DB_PASSWORD for your database user

The client is a Swing window, so it needs a Java runtime with GUI support. A "headless" JDK cannot open
windows. On a desktop machine this is the default. On a server without a screen use a virtual display.

## 2. Build and verify

Windows:

    persian-verification\build-and-test.bat

Linux or macOS:

    bash persian-verification/build-and-test.sh

The script compiles the three artifacts into `persian-verification/build/dist/`, runs the verification
suite, and exits non-zero if anything fails. Run it before every demonstration.

## 3. Configuration (no recompiling)

Server machine, in the folder you start the server from:

- `db.properties`: database host, port, name, user and password. Only the server reads it.
- `config.properties`: `dal.factory` (leave the MySQL factory unless you know otherwise).
- `server.properties` (optional; defaults shown):

      rmi.hostname=192.168.1.20      # the server's LAN address, the one clients can reach
      rmi.registryPort=1099
      rmi.servicePort=1100
      rmi.serviceName=PersianLearningService

Client machine, in the folder you start the client from, `client.properties` (optional):

      server.host=192.168.1.20
      server.registryPort=1099
      server.serviceName=PersianLearningService
      server.pollSeconds=5
      server.timeoutMillis=10000

Any of these can also be given on the command line, for example `-Dserver.host=192.168.1.20`.
`rmi.hostname` on the server must be the address clients type, otherwise clients get a stub that points
at `localhost` and cannot connect.

## 4. Start order

1. Start MySQL.
2. Start the server first: `persian-verification\run-server.bat 192.168.1.20`. Wait for the log line
   `Server ready` (it shows the registry port, the service port and the service name). Type `stop` and press
   Enter, or press Ctrl+C, to shut down gracefully. The server unbinds first, waits up to 5 seconds for
   running calls, then exits without corrupting stored content.
3. Start each client: `persian-verification\run-client.bat 192.168.1.20`. The client connects once the
   handshake succeeds; if it cannot, it shows one of the messages in section 9.

## 5. Local run (one machine)

Use `localhost` for the server host (the default) and run the server and one client on the same machine.
All the steps above apply; the firewall step can be skipped.

## 6. Two-machine run

On the server machine:

1. Find its LAN address (`ipconfig`) and set `rmi.hostname` to it.
2. Allow inbound TCP connections on the two ports for the classroom subnet (see the firewall table).
3. Start the server as in section 4.

On each client machine: set `server.host` to the server's LAN address and start the client.

## 7. Firewall rules (AR-DP-07)

| Port | Protocol | Direction | Purpose |
|---|---|---|---|
| 1099 (`rmi.registryPort`) | TCP | client to server | RMI registry lookup |
| 1100 (`rmi.servicePort`) | TCP | client to server | The exported remote facade |

Windows example, run as administrator on the server:

    netsh advfirewall firewall add rule name="PersianApp RMI registry" dir=in action=allow protocol=TCP localport=1099
    netsh advfirewall firewall add rule name="PersianApp RMI service" dir=in action=allow protocol=TCP localport=1100

If you change the ports, change the rules to match.

## 8. Verifying connectivity

1. From a client machine, check the server is reachable: `Test-NetConnection 192.168.1.20 -Port 1099`
   (PowerShell) should report `TcpTestSucceeded : True`. Do the same for port 1100.
2. Start the client. If it opens the main window and its data loads, the connection works.
3. Check the server log for the `Server ready` line from step 4 and for any warnings during the client's session.

## 9. Troubleshooting

| Message or symptom | Cause | Fix |
|---|---|---|
| "Nothing is bound as ... is the server started with the same service name?" | Server not running, or different `serviceName` | Start the server; make both sides use the same name |
| Transport failure, connection refused or timed out | Wrong host or registry port, or a firewall blocks it | Check `server.host`, the firewall table, and `Test-NetConnection` |
| "The client uses contract version X but the server uses Y" | Client and server built from different contracts | Rebuild both from the same contract (`build-and-test`) |
| "Address already in use" on server start | Another server or program holds port 1099 or 1100 | Stop the other program or change the port on both sides |
| Client connects but calls fail with a server error | Server exception (details are only in the server log) | Read the server log at the time of the failed call |

## 9a. End-to-end check (run after the server is up)

    bash persian-verification/run-end-to-end.sh 192.168.1.20 1099

It creates a chapter with structure, content, a glossary entry and a multiple-choice question, opens it as a
learner, checks that the question is shown without its answer key, submits a correct and a wrong answer, and
checks the scores (0 to 100, rule BR-10). It deletes its test chapter at the end. It prints PASS or FAIL for
each check and exits with an error if any check fails.

## 10. What the client does when the connection drops

The client never repeats a change or a submission on its own. An interrupted action shows a message and
an explicit Retry or Reconnect action. A submission whose outcome is unknown is shown as unknown, never as
a result, and is not resubmitted automatically (AR-CL-10, AR-CL-11, AR-FH-07).
