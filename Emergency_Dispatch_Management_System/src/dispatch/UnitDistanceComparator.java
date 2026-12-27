package dispatch;

import units.ResponseUnit;

import java.util.Comparator;

/**
 * Orders response units by total distance travelled, DESCENDING (the unit that has
 * travelled furthest comes first). Units that have travelled exactly the same distance
 * are ordered by ID in ascending lexicographical order.
 *
 * The comparator only talks to the ResponseUnit interface of the object
 * (getTotalDistanceTravelled(), getId())
 */
public class UnitDistanceComparator implements Comparator<ResponseUnit> {

    @Override
    public int compare(ResponseUnit a, ResponseUnit b) {
        // Arguments are swapped on purpose: larger distance must come first.
        int byDistance = Double.compare(b.getTotalDistanceTravelled(), a.getTotalDistanceTravelled());
        if (byDistance != 0) return byDistance;
        return a.getId().compareTo(b.getId());
    }
}
