package app;

import dispatch.DispatchManager;
import exceptions.InvalidOperationException;
import incidents.FireIncident;
import incidents.Incident;
import incidents.MedicalIncident;
import simulation.ActiveResponseRegistry;
import simulation.IncidentResponseTask;
import simulation.ResponseObserver;
import units.Ambulance;
import units.FireEngine;
import units.ResponseUnit;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Automated checks for Assignment 4 (multithreaded response simulation). No Swing is needed:
 * the tests drive the real DispatchManager, IncidentResponseTask and ActiveResponseRegistry with
 * a small recording observer. Run with:   java -cp out app.ThreadScenarios
 *
 *   T1  two response threads overlap in time (central requirement) and both finish correctly
 *   T2  a simulation for an OPEN (not dispatched) incident is rejected
 *   T3  a second simulation for an incident that is already running is rejected
 *   T4  one task completes while another is still active; states change independently
 *   T5  an interrupted sleeping thread leaves the model consistent and can be restarted
 *   T6  an unknown incident is rejected; a model failure in the thread is reported, not fatal
 *   T7  many threads + concurrent dispatch/report on the main thread keep the model consistent
 *   T8  the response runs on a different thread than the caller
 *   T9  Save while a response thread is running writes a consistent snapshot (Save/Load policy)
 *   T10 resolveIncident is all-or-nothing: a failure part-way rolls the unit back
 */
public class ThreadScenarios {

    private static int passed = 0;
    private static int failed = 0;
    private static java.io.PrintStream out = System.out;

    private static void check(String name, boolean condition) {
        if (condition) { passed++; out.println("  PASS  " + name); }
        else           { failed++; out.println("  FAIL  " + name); }
    }

    /** Observer that records events (called from the response threads, hence synchronized). */
    private static class Recorder implements ResponseObserver {
        final ArrayList<String> events = new ArrayList<String>();
        final AtomicInteger running = new AtomicInteger();
        volatile int maxRunning = 0;
        volatile Thread lastThread;

        @Override public void started(String i, String u, long d) {
            lastThread = Thread.currentThread();
            int now = running.incrementAndGet();
            if (now > maxRunning) maxRunning = now;
            add("started " + i);
        }
        @Override public void handling(String i) { add("handling " + i); }
        @Override public void resolved(String i, String u) { running.decrementAndGet(); add("resolved " + i); }
        @Override public void interrupted(String i, String u) { running.decrementAndGet(); add("interrupted " + i); }
        @Override public void failed(String i, String u, String r) { running.decrementAndGet(); add("failed " + i); }
        synchronized void add(String e) { events.add(e); }
        synchronized boolean has(String e) { return events.contains(e); }
    }

    /** What the GUI controller does: reserve, validate, create Runnable + Thread, start. */
    private static Thread start(DispatchManager m, ActiveResponseRegistry reg, Recorder rec, String id, long delay) {
        if (!reg.reserve(id)) return null;
        try {
            String unitId = m.requireAssignedForResponse(id);
            Thread t = new Thread(new IncidentResponseTask(m, id, unitId, reg, rec, delay), "response-" + id);
            reg.bind(id, t);
            t.start();
            return t;
        } catch (RuntimeException e) {
            reg.release(id);
            throw e;
        }
    }

    private static boolean rejects(Runnable r) {
        try { r.run(); return false; } catch (InvalidOperationException e) { return true; }
    }

    private static DispatchManager twoPairs() {
        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("U01", "Central Ambulance", 100, 1.1, 80, 0));
        m.addUnit(new FireEngine("U02", "Central Fire Engine", 80, 1.2, 150, 3000));
        m.addIncident(new MedicalIncident("I01", "Road accident", 12, 4, 2, 1));
        m.addIncident(new FireIncident("I02", "Warehouse fire", 18, 5, 500, true));
        return m;
    }

    public static void main(String[] args) throws Exception {
        // The Assignment 2 model prints progress lines ("DISPATCHED: ..."); hide them so that only
        // the PASS / FAIL lines are visible. Pass -v as the first argument to see everything.
        final java.io.PrintStream console = System.out;
        if (!(args.length > 0 && args[0].equals("-v"))) {
            System.setOut(new java.io.PrintStream(new java.io.OutputStream() {
                @Override public void write(int b) { }
            }));
        }
        out = console;
        out.println("=== Assignment 4 thread scenarios ===");

        // ---------------- T1 ----------------
        out.println("T1  two concurrent responses");
        {
            DispatchManager m = twoPairs();
            ActiveResponseRegistry reg = new ActiveResponseRegistry();
            Recorder rec = new Recorder();
            m.dispatchBestUnit("I01");
            m.dispatchBestUnit("I02");
            check("I01 ASSIGNED to U01", m.findIncident("I01").isAssigned() && "U01".equals(m.findIncident("I01").getAssignedUnitId()));
            check("I02 ASSIGNED to U02", m.findIncident("I02").isAssigned() && "U02".equals(m.findIncident("I02").getAssignedUnitId()));
            check("U01 and U02 unavailable", !m.findUnit("U01").isAvailable() && !m.findUnit("U02").isAvailable());
            double fuelBefore = ((Ambulance) m.findUnit("U01")).getFuelLevel();
            int completedBefore = m.findUnit("U01").getCompletedIncidents();

            Thread t1 = start(m, reg, rec, "I01", 1500);
            Thread t2 = start(m, reg, rec, "I02", 1500);
            Thread.sleep(300);
            check("both threads alive at the same time", t1.isAlive() && t2.isAlive());
            check("registry reports 2 active responses", reg.activeCount() == 2);
            // ordinary operations while the threads sleep (what the GUI would do)
            long t0 = System.nanoTime();
            String report = m.generateReport();
            String listing = m.getUnitsListing();
            long ms = (System.nanoTime() - t0) / 1_000_000;
            check("report / listing work during the simulation (" + ms + " ms)", report.contains("SYSTEM REPORT") && listing.contains("U01") && ms < 500);
            check("incidents still ASSIGNED while sleeping", m.findIncident("I01").isAssigned() && m.findIncident("I02").isAssigned());
            t1.join(); t2.join();
            check("I01 RESOLVED", m.findIncident("I01").isResolved());
            check("I02 RESOLVED", m.findIncident("I02").isResolved());
            check("U01 available, assigned id cleared", m.findUnit("U01").isAvailable() && m.findUnit("U01").getAssignedIncidentId() == null);
            check("U02 available, assigned id cleared", m.findUnit("U02").isAvailable() && m.findUnit("U02").getAssignedIncidentId() == null);
            check("completed incidents incremented", m.findUnit("U01").getCompletedIncidents() == completedBefore + 1
                    && m.findUnit("U02").getCompletedIncidents() == 1);
            check("resources updated (U01 fuel changed)", ((Ambulance) m.findUnit("U01")).getFuelLevel() != fuelBefore);
            check("observer saw both overlap (max running = 2)", rec.maxRunning == 2);
            check("registry empty afterwards", !reg.hasActive());
        }

        // ---------------- T2 / T3 ----------------
        out.println("T2  OPEN incident rejected   T3  duplicate rejected");
        {
            final DispatchManager m = twoPairs();
            final ActiveResponseRegistry reg = new ActiveResponseRegistry();
            final Recorder rec = new Recorder();
            check("OPEN incident I01: simulation rejected", rejects(new Runnable() { public void run() { start(m, reg, rec, "I01", 100); } }));
            check("rejected start leaves nothing reserved", !reg.isActive("I01"));
            m.dispatchBestUnit("I01");
            Thread t = start(m, reg, rec, "I01", 800);
            check("first start returns a thread", t != null);
            check("second start for the same incident creates no thread", start(m, reg, rec, "I01", 800) == null);
            check("exactly one 'started I01' event", count(rec, "started I01") == 1 || waitCount(rec, "started I01", 1));
            t.join();
            check("only one resolution happened", m.findUnit("U01").getCompletedIncidents() == 1 && count(rec, "failed I01") == 0);
            check("after completion the incident is RESOLVED so a restart is rejected",
                    rejects(new Runnable() { public void run() { start(m, reg, rec, "I01", 100); } }));
        }

        // ---------------- T4 ----------------
        out.println("T4  independent completion");
        {
            DispatchManager m = twoPairs();
            ActiveResponseRegistry reg = new ActiveResponseRegistry();
            Recorder rec = new Recorder();
            m.dispatchBestUnit("I01"); m.dispatchBestUnit("I02");
            Thread fast = start(m, reg, rec, "I01", 300);
            Thread slow = start(m, reg, rec, "I02", 1500);
            fast.join();
            check("fast task finished while slow task still active", slow.isAlive() && reg.isActive("I02") && !reg.isActive("I01"));
            check("I01 RESOLVED + U01 available while I02 still ASSIGNED + U02 busy",
                    m.findIncident("I01").isResolved() && m.findUnit("U01").isAvailable()
                    && m.findIncident("I02").isAssigned() && !m.findUnit("U02").isAvailable());
            slow.join();
            check("slow task then completes independently", m.findIncident("I02").isResolved() && m.findUnit("U02").isAvailable());
        }

        // ---------------- T5 ----------------
        out.println("T5  interruption");
        {
            DispatchManager m = twoPairs();
            ActiveResponseRegistry reg = new ActiveResponseRegistry();
            Recorder rec = new Recorder();
            m.dispatchBestUnit("I01");
            Thread t = start(m, reg, rec, "I01", 10_000);
            Thread.sleep(200);
            check("interrupt() reaches the running response", reg.interrupt("I01"));
            t.join(3000);
            check("thread ended promptly instead of sleeping 10 s", !t.isAlive());
            check("observer told about the interruption", rec.has("interrupted I01") && !rec.has("resolved I01"));
            check("incident still ASSIGNED, unit still busy (model consistent)",
                    m.findIncident("I01").isAssigned() && !m.findUnit("U01").isAvailable()
                    && "I01".equals(m.findUnit("U01").getAssignedIncidentId()));
            check("registry released after interruption", !reg.isActive("I01"));
            Thread again = start(m, reg, rec, "I01", 200);
            again.join();
            check("response can be started again and then resolves", m.findIncident("I01").isResolved() && m.findUnit("U01").isAvailable());
        }

        // ---------------- T6 ----------------
        out.println("T6  unknown incident / failure inside the thread");
        {
            final DispatchManager m = twoPairs();
            final ActiveResponseRegistry reg = new ActiveResponseRegistry();
            final Recorder rec = new Recorder();
            check("unknown incident rejected", rejects(new Runnable() { public void run() { start(m, reg, rec, "I99", 100); } }));
            check("unknown incident leaves nothing reserved", !reg.hasActive());
            m.dispatchBestUnit("I01");
            Thread t = start(m, reg, rec, "I01", 600);
            m.resolveIncident("I01");                       // someone resolves it by hand meanwhile
            t.join();
            check("late resolution error was reported by the thread, not thrown", rec.has("failed I01"));
            check("model stays consistent after the failed task", m.findIncident("I01").isResolved()
                    && m.findUnit("U01").isAvailable() && m.findUnit("U01").getCompletedIncidents() == 1);
            check("registry released after failure", !reg.hasActive());
        }

        // ---------------- T7 ----------------
        out.println("T7  stress: 60 concurrent responses + main-thread operations");
        {
            final int N = 60;
            final DispatchManager m = new DispatchManager();
            for (int i = 0; i < N; i++) {
                m.addUnit(new Ambulance(String.format("U%03d", i), "Amb" + i, 100, 1.1, 80, 0));
                m.addIncident(new MedicalIncident(String.format("I%03d", i), "Case" + i, 5 + (i % 7), 1 + (i % 5), 2, 1));
            }
            ActiveResponseRegistry reg = new ActiveResponseRegistry();
            Recorder rec = new Recorder();
            ArrayList<Thread> threads = new ArrayList<Thread>();
            for (int i = 0; i < N; i++) {
                String id = String.format("I%03d", i);
                m.dispatchBestUnit(id);
                threads.add(start(m, reg, rec, id, 100 + (i % 10) * 30));
            }
            int reports = 0;
            boolean consistentDuring = true;
            while (reg.hasActive()) {                       // main thread keeps using the model
                String r = m.generateReport();
                int avail, assigned, resolved;
                synchronized (m) {                          // one consistent snapshot of three queries
                    avail = m.getAvailableUnits().size();
                    assigned = m.getIncidentsByStatus(Incident.ASSIGNED).size();
                    resolved = m.getIncidentsByStatus(Incident.RESOLVED).size();
                }
                reports++;
                // Invariant of this scenario: every ASSIGNED incident has exactly one busy unit and
                // every incident is either ASSIGNED or RESOLVED. A half-finished resolve would break it.
                if (r.isEmpty() || avail + assigned != N || assigned + resolved != N) consistentDuring = false;
                Thread.sleep(2);
            }
            for (Thread t : threads) t.join();
            check("invariants held in every one of " + reports + " snapshots taken while threads ran", consistentDuring && reports > 0);
            int resolved = 0, available = 0, completed = 0;
            boolean linksClear = true;
            for (int i = 0; i < N; i++) {
                Incident in = m.findIncident(String.format("I%03d", i));
                ResponseUnit u = m.findUnit(String.format("U%03d", i));
                if (in.isResolved()) resolved++;
                if (u.isAvailable()) available++;
                completed += u.getCompletedIncidents();
                if (u.getAssignedIncidentId() != null) linksClear = false;
            }
            check("all " + N + " incidents RESOLVED", resolved == N);
            check("all " + N + " units available again", available == N);
            check("completed incidents total exactly " + N + " (no lost update)", completed == N);
            check("no unit keeps a stale assignedIncidentId", linksClear);
            check("registry empty", !reg.hasActive());
        }

        // ---------------- T8 ----------------
        out.println("T8  work runs on a different thread");
        {
            DispatchManager m = twoPairs();
            ActiveResponseRegistry reg = new ActiveResponseRegistry();
            Recorder rec = new Recorder();
            m.dispatchBestUnit("I01");
            Thread t = start(m, reg, rec, "I01", 200);
            t.join();
            check("task body ran on 'response-I01', not on main", rec.lastThread != Thread.currentThread()
                    && "response-I01".equals(rec.lastThread.getName()));
        }

        // ---------------- T9 ----------------
        out.println("T9  Save while a response is running (policy: Save allowed, written as ASSIGNED)");
        {
            DispatchManager m = twoPairs();
            ActiveResponseRegistry reg = new ActiveResponseRegistry();
            Recorder rec = new Recorder();
            m.dispatchBestUnit("I01");
            m.dispatchBestUnit("I02");
            Thread t1 = start(m, reg, rec, "I01", 1200);
            Thread t2 = start(m, reg, rec, "I02", 1200);
            String prefix = "test_tmp_t9";
            m.saveState(prefix);
            check("registry still reports 2 running after Save", reg.activeCount() == 2);
            DispatchManager copy = new DispatchManager();
            copy.loadState(prefix);
            check("saved incident I01 is ASSIGNED (thread not saved)", copy.findIncident("I01").isAssigned());
            check("saved unit U01 is busy and linked to I01",
                    !copy.findUnit("U01").isAvailable() && "I01".equals(copy.findUnit("U01").getAssignedIncidentId()));
            t1.join(); t2.join();
            check("running threads were unaffected by the Save (both RESOLVED)",
                    m.findIncident("I01").isResolved() && m.findIncident("I02").isResolved());
            java.io.File f1 = new java.io.File(prefix + "_units.csv");
            java.io.File f2 = new java.io.File(prefix + "_incidents.csv");
            f1.delete(); f2.delete();
        }

        // ---------------- T10 ----------------
        out.println("T10  resolveIncident is all-or-nothing (failure leaves no half-updated state)");
        {
            DispatchManager m = new DispatchManager();
            Ambulance amb = new Ambulance("U01", "Amb", 100, 1.1, 80, 0);
            m.addUnit(amb);
            m.addIncident(new MedicalIncident("I01", "Case", 10, 3, 2, 1));
            m.dispatchBestUnit("I01");
            amb.restoreResourceState(0.5, 0);               // not enough fuel left for the return leg
            String before = amb.displayInfo();
            boolean threw = false;
            try { m.resolveIncident("I01"); } catch (RuntimeException e) { threw = true; }
            check("resolution fails when the unit lacks fuel", threw);
            check("incident still ASSIGNED", m.findIncident("I01").isAssigned());
            check("unit still busy, same assignment, nothing completed",
                    !amb.isAvailable() && "I01".equals(amb.getAssignedIncidentId()) && amb.getCompletedIncidents() == 0);
            check("unit resources and distance rolled back exactly", before.equals(amb.displayInfo()));
        }

        out.println("\nResult: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) System.exit(1);
    }

    private static synchronized int count(Recorder r, String e) {
        int n = 0;
        synchronized (r) { for (String s : r.events) if (s.equals(e)) n++; }
        return n;
    }

    private static boolean waitCount(Recorder r, String e, int want) throws InterruptedException {
        for (int i = 0; i < 50; i++) { if (count(r, e) == want) return true; Thread.sleep(20); }
        return false;
    }
}
