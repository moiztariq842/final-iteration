# Persian Learning App — Iteration 5

## Install on Windows 11 x64

Each setup is an offline Windows executable. Use an administrator account for setup. Open the installed edition from the Windows Start menu afterward.

| Setup file | Install it on | Settings |
| --- | --- | --- |
| PersianLearning-Desktop-Setup.exe | The computer running the standalone app | Bundled MySQL on TCP 3307 by default |
| PersianLearning-Server-Setup.exe | The computer hosting the distributed app | Bundled MySQL on TCP 3308, RMI registry on 1099, and RMI service on 1100 by default |
| PersianLearning-Client-Setup.exe | Each computer accessing the distributed app | Server address, registry port, and service name |

For one computer, set the distributed server and client address to **localhost**. For two computers, enter the server's reachable classroom IP address or DNS name in both installers. Select the server firewall task if Windows Firewall is enabled and the networks are in the Private or Domain profile. Use the same registry port and service name on both sides. MySQL listens on the database machine's loopback address.

Start the Server shortcut first and wait for **Server ready** in its console. Then open the Client shortcut. To stop the Java server, type **stop** and press Enter. MySQL runs as a Windows service.

The installers create separate data directories under **%ProgramData%\PersianLearning**. A first install creates an empty database. Uninstall through Windows **Installed apps**. The uninstaller removes the app files, Start menu entry, and its service and firewall registrations. Reinstall the same edition to reopen its retained database. Rerun setup to edit the configured network values. Stop the Java server before repairing or uninstalling it.

## Build the three EXEs

Use a Windows machine with JDK 21, PowerShell 5.1, and Inno Setup 7.1.1. The application build uses the pre-existing Connector/J and JUnit JARs. The three download filenames, vendor URLs, and expected hashes are in **dependencies.json**. Download those files into **iteration-5\build\downloads** with their listed names.

```powershell
.\iteration-5\Build-Installers.ps1 -InnoCompiler 'C:\Path\To\Inno Setup 7\ISCC.exe'
```

The build compiles the standalone app and the Iteration 4 modules from source, runs the existing unit and localhost RMI tests, and writes the EXEs and SHA-256 checksums to **iteration-5\dist**. Use `-CompileOnly` to build the application JARs and run those tests without the external installer payloads. For a classroom handoff, download the source archives listed in **dependencies.json** to the same downloads folder and build with `-IncludeSource`. The build verifies and copies them into **dist\third-party-source**. Keep that folder and the [third-party notices](THIRD-PARTY.md) alongside the EXEs.

The installer is interactive by default. For VM testing, use `/VERYSILENT /SUPPRESSMSGBOXES /NORESTART /LOG="C:\path\setup.log"` and the applicable `/DbPort=`, `/HostName=`, `/RegistryPort=`, `/ServicePort=`, `/ServiceName=`, and `/TASKS=lan` options. PowerShell settings errors appear in the Inno Setup log. The Java server writes logs under **%ProgramData%\PersianLearning\Server\logs**. A failed, unfinished first database initialization is retained in an `unfinished-*` directory for diagnosis.

## Installer verification on 11 December 2026

All three installers matched the SHA-256 checksums in the distribution and exited successfully on one Windows 11 x64 PC.

| Edition | Verified with the installed application |
| --- | --- |
| Desktop | The main window opened. The app's data access layer saved a temporary Persian chapter to MySQL, read it back, and deleted it. |
| Server | The bundled MySQL service ran, and the server reported **Server ready** on the default localhost configuration. |
| Client | The main window opened. Through the installed client libraries, the end-to-end test connected to `localhost:1099`, created a chapter and a multiple-choice exercise, submitted correct and incorrect answers, received scores of 100 and 0, and deleted the test chapter. |

The source build also passed 871 automated tests (477 Desktop, 372 Server, and 22 RMI). The two-computer LAN check remains open.

## Demo checklist

- [ ] On clean Windows machines, install all three setups with internet access disabled. Open the Desktop and Client shortcuts as a standard user.
- [ ] In Desktop, create Persian chapter content, submit an exercise, restart, and reopen the chapter.
- [ ] On two machines on one classroom LAN, start the installed Server and connect the installed Client. Create a chapter and question, open the exercise, submit it, and verify the score.
- [ ] Select an occupied port and confirm setup explains the conflict. Start Client while Server is down and confirm it reports the failed connection.
- [ ] Cancel a fresh setup before installation or interrupt an isolated test setup during database provisioning. Rerun with the same edition and verify that startup succeeds.
- [ ] Uninstall and reinstall each database-owning edition. Verify saved data persists and any separately installed MySQL service continues running.
