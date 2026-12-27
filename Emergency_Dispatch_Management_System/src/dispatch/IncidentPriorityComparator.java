package dispatch;

import incidents.Incident;

import java.util.Comparator;

/**
 * Orders incidents from the highest to the lowest priority weight.
 *
 *   1. higher getPriorityWeight() first;
 *   2. if the priorities are equal, the incident CLOSER to the base first;
 *   3. if priority and distance are both equal, ascending incident ID.
 *
 * getPriorityWeight() is a polymorphic method
 */
public class IncidentPriorityComparator implements Comparator<Incident> {

    @Override
    public int compare(Incident a, Incident b) {
        int byPriority = Double.compare(b.getPriorityWeight(), a.getPriorityWeight());
        if (byPriority != 0) return byPriority;

        int byDistance = Double.compare(a.getDistanceFromBase(), b.getDistanceFromBase());
        if (byDistance != 0) return byDistance;

        return a.getId().compareTo(b.getId());
    }
}
