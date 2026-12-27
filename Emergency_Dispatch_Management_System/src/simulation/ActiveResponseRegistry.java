package simulation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps track of which incidents currently have a running response thread. Its only purposes
 * are (1) to stop a second simulation being started for an incident that already has one and
 * (2) to let the GUI show / check what is active. It does NOT hold any emergency-response
 * state: the DispatchManager remains the single authoritative model.
 *
 * It is itself shared between the Swing event-dispatch thread (reserve / bind) and the
 * background threads (release), so every method is synchronized on this registry. The
 * reserve(...) method performs "is it already running? if not, mark it running" as ONE
 * indivisible step, which is what prevents two threads for the same incident even if two
 * start requests arrive at nearly the same moment.
 */
public class ActiveResponseRegistry {

    /** incident ID -> its response thread (null only between reserve() and bind()). */
    private final Map<String, Thread> active = new HashMap<String, Thread>();

    /**
     * Atomically marks the incident as having an active response.
     * @return false (and changes nothing) if a response for this incident is already active.
     */
    public synchronized boolean reserve(String incidentId) {
        if (active.containsKey(incidentId)) return false;
        active.put(incidentId, null);
        return true;
    }

    /** Remembers the thread of a reserved incident so that it can be interrupted later. */
    public synchronized void bind(String incidentId, Thread thread) {
        if (active.containsKey(incidentId)) active.put(incidentId, thread);
    }

    /** Called when a response has finished (success, failure or interruption) or never started. */
    public synchronized void release(String incidentId) {
        active.remove(incidentId);
    }

    public synchronized boolean isActive(String incidentId) {
        return active.containsKey(incidentId);
    }

    public synchronized boolean hasActive() {
        return !active.isEmpty();
    }

    public synchronized int activeCount() {
        return active.size();
    }

    /** A sorted snapshot copy of the IDs of incidents being handled right now. */
    public synchronized ArrayList<String> activeIncidentIds() {
        ArrayList<String> ids = new ArrayList<String>(active.keySet());
        Collections.sort(ids);
        return ids;
    }

    /** Interrupts the response thread of one incident (used by tests / shutdown). */
    public synchronized boolean interrupt(String incidentId) {
        Thread t = active.get(incidentId);
        if (t == null) return false;
        t.interrupt();
        return true;
    }

    /** Interrupts every running response thread. */
    public synchronized void interruptAll() {
        for (Thread t : active.values()) if (t != null) t.interrupt();
    }
}
