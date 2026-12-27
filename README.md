# Emergency Dispatch and Response Control System

This Java desktop simulator assigns response units to incidents and tracks each response on a separate thread. You can dispatch another unit, view the status chart or save a snapshot while a response is in progress.

## Run locally

Use a JDK with a desktop display. The application uses the Java standard library and was tested with JDK 21. Run these commands from the repository root.

```sh
cd Emergency_Dispatch_Management_System
javac -d out -sourcepath src src/app/*.java
java -cp out app.Main
```

The program reads the supplied CSV files from the current project folder.

## Try two simultaneous responses

1. Choose **File → Load** and enter `a4demo` to load a road accident and a warehouse fire.
2. Enter `I01` and choose **Dispatch Incident**. Repeat with `I02`.
3. Select **Start Response** for `I01`, then for `I02` within five seconds.
4. Open **System Report**. Each unit becomes available again as its incident resolves.

Try starting the same response twice. The second request is rejected without starting another worker. Loading the `sample` data instead gives you six incidents in different states.

## Design

| Component | Behaviour |
| --- | --- |
| [Dispatch manager](Emergency_Dispatch_Management_System/src/dispatch/DispatchManager.java) | Filters out busy or unsuitable units and ranks the remaining candidates by estimated arrival time and resources. |
| [Response registry](Emergency_Dispatch_Management_System/src/simulation/ActiveResponseRegistry.java) | Reserves each incident ID in a single synchronized operation to prevent duplicate workers. |
| [Response task](Emergency_Dispatch_Management_System/src/simulation/IncidentResponseTask.java) | Simulates the response on a background thread and releases the reservation after success, interruption or failure. |
| [Swing observer](Emergency_Dispatch_Management_System/src/controller/SwingResponseObserver.java) | Sends status updates to the Swing event dispatch thread. |

Saving takes a consistent snapshot, then writes the files after releasing the model lock. The application blocks loading a replacement model while responses are active.

## Tests

After compiling, run the following commands from the project folder.

```sh
java -cp out app.TestScenarios
java -cp out app.ThreadScenarios
```

These suites cover 129 model checks and 51 concurrency checks. The stress test starts 60 responses, samples the model while they run and checks for lost updates, stale assignments and duplicate completions.

Run `java -cp out app.GuiScenarios` separately on a machine with a display to exercise the interface.

See the [project notes](Emergency_Dispatch_Management_System/README.txt) for the package layout, persistence format and threading details.
