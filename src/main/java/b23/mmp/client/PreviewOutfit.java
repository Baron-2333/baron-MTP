package b23.mmp.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

public final class PreviewOutfit<S, M> {
    private final Map<S, List<M>> choices = new HashMap<>();
    private S selectedSlot;
    private M selected;

    public PreviewOutfit(Map<S, List<M>> available) {
        available.forEach((key, values) -> choices.put(key, List.copyOf(values)));
    }

    public M get(S slot) { return Objects.equals(slot, selectedSlot) ? selected : null; }

    public void clear() {
        selectedSlot = null;
        selected = null;
    }

    public void select(S slot, M material) {
        if (material == null || !choices.getOrDefault(slot, List.of()).contains(material)) return;
        selectedSlot = slot;
        selected = material;
    }

    public void randomize(S slot, RandomGenerator random) {
        var values = choices.getOrDefault(slot, List.of());
        if (values.isEmpty()) {
            clear();
            return;
        }
        M previous = get(slot);
        int last = previous == null ? -1 : values.indexOf(previous);
        int next = random.nextInt(values.size() - (last >= 0 && values.size() > 1 ? 1 : 0));
        if (last >= 0 && values.size() > 1 && next >= last) next++;
        select(slot, values.get(next));
    }
}
