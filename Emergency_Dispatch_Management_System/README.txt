================================================================================
ADVANCED PROGRAMMING CSE 201 (M'26) - ASSIGNMENT 4
Concurrent Emergency Response Control Centre
(Assignment 3 Swing/AWT application + background response threads)
================================================================================

1. COMPILATION COMMAND (exact)
   Prerequisite: standard JDK 8 or newer (tested with JDK 21). No IDE, no build
   tool, no external library.

   Open a terminal in the project folder that CONTAINS `src` and this README
   (Emergency_Dispatch_Management_System). The `out` folder is created by the
   command below.

   Linux / macOS:
     javac -d out -sourcepath src src/app/*.java

   Windows (cmd / PowerShell):
     javac -d out -sourcepath src src\app\*.java

   (-sourcepath src lets javac find and compile every other package that the
   classes in src/app use, so all 94 classes are built with this one command.)


2. EXECUTION COMMAND (exact)
     java -cp out app.Main


3. PACKAGE / WORKING-DIRECTORY INFORMATION
   * Run both commands from the project folder (the one containing `src`).
   * Main class: app.Main (package app). Class path: out.
   * Save / Load use file names relative to the working directory, so
     sample_units.csv, sample_incidents.csv, a4demo_units.csv and
     a4demo_incidents.csv (next to `src`) are found by typing the prefix
     `sample` or `a4demo` in the File -> Load dialog.
   * No absolute paths are used. No images or other resources are needed.

   Packages
     app          Main (GUI entry), ConsoleMain, TestScenarios (A2 tests),
                  ThreadScenarios and GuiScenarios (A4 tests)
     simulation   IncidentResponseTask, ActiveResponseRegistry, ResponseObserver
                  (new in A4; no Swing code)
     gui          Swing/AWT view classes
     controller   event listeners (incl. the new ResponseSimulationController
                  and SwingResponseObserver)
     dispatch, units, incidents, capabilities, exceptions
                  the Assignment 2/3 model (unchanged design)


4. CLASS IMPLEMENTING Runnable
   simulation.IncidentResponseTask  (implements Runnable)
   It stores only the DispatchManager, the incident ID, the unit ID (for
   messages), the delay, the active-response registry and a ResponseObserver.
   It owns no unit/incident state and contains no dispatch or resolution rules.


5. WHAT HAPPENS INSIDE run()
   1. Reports that handling has started ("Response simulation for I01 started",
      "Incident I01 is being handled...").
   2. Thread.sleep(delay) - the simulated handling time, on the background thread.
   3. Calls the EXISTING model.resolveIncident(incidentId): incident ASSIGNED ->
      RESOLVED, unit busy -> available, assignedIncidentId cleared,
      completedIncidents incremented, resources updated. The logic is not copied.
   4. Reports the outcome (resolved / interrupted / failed) so the GUI is
      refreshed (see item 10).
   The incident is removed from the active-response registry in a finally block.
   run() never selects a unit: dispatchBestUnit() already did that, before the
   thread existed. "Dispatch Incident" and "Start Response" are separate buttons.


6. HOW A RESPONSE SIMULATION IS STARTED
   The new "Start Response" button (OperationsPanel) is handled by
   ResponseSimulationController.StartResponseListener, which:
     a - reads the Incident ID field;
     b - registry.reserve(id) - rejects the click if a simulation is already running;
     c - model.requireAssignedForResponse(id) - the incident must exist and be
        ASSIGNED; an OPEN, RESOLVED or unknown incident is rejected with a message
        (and the reservation is undone);
     d - Runnable task = new IncidentResponseTask(...);
        Thread thread = new Thread(task, "response-" + id);
        thread.start();
   thread.start() is used, never run(): start() makes the JVM execute run() in a
   NEW thread, whereas calling run() directly would execute the body (including
   the sleep) on the Swing event-dispatch thread and freeze the window. The click
   returns in a few milliseconds, so a second response can be started while the
   first is still sleeping. Response threads are daemon threads.


7. RULE USED FOR THE SIMULATED DELAY
   delay = 3000 ms + 500 ms x incident severity   (severity 1..5 -> 3.5 s .. 5.5 s)
   Example: I01 (severity 4) takes 5.0 s, I02 (severity 5) takes 5.5 s.
   Implemented once, in IncidentResponseTask.delayForSeverity().


8. WHERE SYNCHRONIZATION IS USED AND WHY
   Shared mutable state: the two HashMaps (units, incidents) and the
   ResponseUnit / Incident objects inside them. The event-dispatch thread
   (add, dispatch, listings, report, chart, save, load) and the response threads
   (resolveIncident) use the same DispatchManager.
   * DispatchManager methods that change or traverse that state are
     `synchronized` on the manager: add/remove/find, dispatchBestUnit,
     resolveIncident, the query/listing/report methods, the small snapshot
     getters, saveState (snapshot part) and loadState (commit part).
     WHY: resolveIncident changes several related things (incident status, unit
     availability, assignedIncidentId, completedIncidents, resources). Being
     synchronized, they happen as one indivisible step, so no other thread can
     dispatch a half-released unit and no report can show "incident RESOLVED but
     unit still busy". HashMap is not thread-safe either, so find/add/remove/
     iteration must not overlap.
   * resolveIncident is all-or-nothing: if one of its resource-consuming steps
     throws, the unit is restored to its previous state.
   * Thread.sleep() is never executed inside a synchronized method; the lock is
     held only for the short state change, so one simulation never makes another wait.
   * saveState builds the file text inside one short synchronized block and writes
     the files after releasing the lock; loadState parses into local maps without
     the lock and only locks to commit them.
   * NOT synchronized (no shared state or lock already held): getPolicy(), private
     helpers called from synchronized methods, static parsing helpers, the unit
     and incident classes themselves.
   * ActiveResponseRegistry: all methods synchronized (small shared object:
     reserve on the EDT, release on the response threads).
   * The view contains no synchronized code; the model returns Strings / int[]
     snapshots. No Lock, semaphore or concurrent collection is used.


9. HOW DUPLICATE SIMULATIONS FOR THE SAME INCIDENT ARE PREVENTED
    ActiveResponseRegistry keeps the IDs of incidents that have a running
    response. reserve(id) checks AND inserts inside one synchronized method, so
    two presses can never both succeed; the second shows "A response simulation
    for incident I01 is already running; no second thread was started." The ID
    is released when the task ends (resolved, interrupted or failed). After a
    simulation the incident is RESOLVED, so it cannot be started again. The manual
    "Resolve Incident" button is refused for an incident whose thread is running.


10. HOW THE BACKGROUND THREAD CAUSES THE SWING GUI TO REFRESH
    The response thread never touches a Swing component. It calls methods of the
    ResponseObserver interface; the implementation, SwingResponseObserver, hands
    a small Runnable to SwingUtilities.invokeLater(...). That Runnable runs on the
    event-dispatch thread and
      - appends the message to the JTextArea display and the status line
        ("Incident I01 resolved.", "I01 -> RESOLVED, U01 -> available, ..."),
      - updates the "Active responses" label,
      - repaints the AWT status chart (StatusChartPanel) from the model.
    The "started" and "is being handled" messages use invokeLater the same way.


11. HOW InterruptedException IS HANDLED
    run() catches the InterruptedException thrown by Thread.sleep(), restores the
    interrupt status with Thread.currentThread().interrupt(), does NOT call
    resolveIncident(), and reports "interrupted" in the GUI. The application does
    not crash; the incident stays ASSIGNED and its unit stays busy (the model is
    consistent), the registry entry is released (finally block) and the response
    can be started again. The catch block is not empty. Any other recoverable
    RuntimeException inside the thread is caught and shown as "failed: <reason>"
    and never terminates the application. There is no cancel button (not
    required); interruption is exercised by test T5 in app.ThreadScenarios.


12. POLICY FOR SAVE / LOAD WHILE THREADS ARE ACTIVE
    SAVE is allowed at any time. saveState() takes one consistent snapshot: an
    incident with a running simulation is written as ASSIGNED and its unit as
    busy; threads themselves are not saved. After a later Load the incident is
    ASSIGNED and "Start Response" can run it again. The result message lists the
    simulations that were still running.
    LOAD is REFUSED while any simulation is running ("Cannot load while 2 response
    simulation(s) are running ([I01, I02]). Wait until they finish, then load
    again."), because loading replaces the whole model that the running threads
    are about to modify. Nothing changes and no dialog is shown.


13. REPRODUCING THE TWO-CONCURRENT-RESPONSE TEST
    1. Compile and run (items 1 and 2).
    2. File -> Load, prefix  a4demo  -> OK.
       (U01 Ambulance, U02 Fire Engine; I01 Medical, I02 Fire; all OPEN.)
    3. Incident ID I01 -> Dispatch Incident  (I01 ASSIGNED to U01).
       Incident ID I02 -> Dispatch Incident  (I02 ASSIGNED to U02).
       Both units are now unavailable.
    4. Incident ID I01 -> Start Response; then, within 5 seconds,
       Incident ID I02 -> Start Response.
       The label shows "Active responses (2): I01, I02".
    5. While they run, click All Units / All Incidents / System Report: the GUI
       stays responsive.
    6. After about 5.0 s (I01) and 5.5 s (I02): both incidents RESOLVED, U01 and
       U02 available, completed incidents 1 each, fuel consumed, the chart's Busy
       bar back to 0, and "Incident I01 resolved." / "Incident I02 resolved." in
       the display.

    Other cases (any time while a simulation is running):
      * Start Response for an OPEN, never-dispatched incident -> rejected.
      * Start Response twice for the same incident -> second one rejected, only
        one thread exists.
      * I01 finishes (5.0 s) while I02 is still active: I01/U01 update
        independently of I02/U02.
      * File -> Load -> refused; File -> Save -> allowed (item 12).
      * Alternative data: prefix  sample  already has I01 (U01) and I05 (S01)
        ASSIGNED; press Start Response for each.

    Automated checks (optional, run from the project folder):
      java -cp out app.ThreadScenarios    51 checks, no GUI, about 10 s
      java -cp out app.GuiScenarios       18 checks on the real window; needs a
                                          display (headless Linux:
                                          xvfb-run -a java -cp out app.GuiScenarios)
      java -cp out app.TestScenarios      129 Assignment 2 model checks


================================================================================
SUPPLEMENTARY INFORMATION
================================================================================

Preserved Assignment 3 functionality
  Nothing was removed or replaced. The same DispatchManager (HashMap / ArrayList /
  HashSet collections), polymorphic unit and incident hierarchies, Swing GUI
  (forms, views, preview, dispatch, resolve, report, File -> Save / Load), AWT
  status chart and persistence are used. Threading was added around them. Edits to
  existing classes: DispatchManager (synchronized + small validation/snapshot
  getters), OperationsPanel (one "Start Response" button and one label),
  OutputPanel (append + short activity log), Feedback, DispatchController,
  FileMenuController, AppController, StatusChartPanel (reads one model snapshot).

Persistence files (pipe-delimited, unchanged A2/A3 format, relative to the working folder)
  <prefix>_units.csv      TYPE|id|name|maxSpeed|trafficFactor|totalDistance|available|
                          assignedIncidentId|completedIncidents|fuel|battery|water|supplies|patients
                          (-1 in a resource column = the unit has no such resource)
  <prefix>_incidents.csv  TYPE|id|description|distance|severity|status|assignedUnitId|extra1|extra2
  Supplied data
    a4demo_*.csv   two units and two OPEN incidents for the required demonstration
    sample_*.csv   6 units and 6 incidents of every type, mixed OPEN/ASSIGNED/RESOLVED
  The Save dialog proposes the prefix `demo` and asks before overwriting existing
  files. Load cross-checks assignment links and reports/repairs inconsistencies.

Project layout
  README.txt
  a4demo_units.csv, a4demo_incidents.csv, sample_units.csv, sample_incidents.csv
  src/app          Main, ConsoleMain, TestScenarios, ThreadScenarios, GuiScenarios
  src/simulation   IncidentResponseTask, ActiveResponseRegistry, ResponseObserver
  src/gui          MainFrame, UnitFormPanel, IncidentFormPanel, OperationsPanel,
                   OutputPanel, StatusChartPanel, UnitType, IncidentType, UnitField
  src/controller   AppController, UnitFormController, IncidentFormController,
                   ViewController, DispatchController, FileMenuController,
                   ResponseSimulationController, SwingResponseObserver, Feedback,
                   SafeAction, InputParser
  src/dispatch     DispatchManager, DispatchPolicy, UnitDistanceComparator,
                   IncidentPriorityComparator
  src/units        ResponseUnit, GroundResponseUnit, Ambulance, FireEngine,
                   RepairVan, SearchDrone, SecurityResponseUnit
  src/incidents    Incident, MedicalIncident, FireIncident, InfrastructureIncident,
                   SearchIncident, SecurityIncident
  src/capabilities FuelPowered, BatteryPowered, WaterCarrier, SupplyCarrier, PatientCarrier
  src/exceptions   InvalidOperationException, DuplicateIdException,
                   NoSuitableUnitException, InsufficientResourceException

ChatGPT was used for debugging.
